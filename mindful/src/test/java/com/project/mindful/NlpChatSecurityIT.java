package com.project.mindful;

import com.project.mindful.analysis.AnalysisQueries;
import com.project.mindful.analysis.internal.models.NlpResult;
import com.project.mindful.analysis.internal.repositories.NlpResultRepository;

import com.project.mindful.community.internal.chat.ChatMessageRepository;

import com.project.mindful.community.internal.chat.ChatMessage;

import com.project.mindful.community.internal.discussion.BlogRepository;

import com.project.mindful.community.internal.discussion.PostRepository;

import com.project.mindful.community.internal.discussion.Blog;

import com.project.mindful.community.internal.discussion.Post;

import com.project.mindful.community.internal.membership.CommunityMemberRepository;

import com.project.mindful.community.internal.membership.CommunityRepository;

import com.project.mindful.community.internal.membership.Community;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.accounts.internal.services.JwtService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles("integration-test")
@Import(MySqlTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ExtendWith(OutputCaptureExtension.class)
class NlpChatSecurityIT {
    private static final String VALID_PREDICTION = """
            {"prediction":"synthetic-label","confidence":0.625}
            """;
    private static final AtomicInteger CALLS = new AtomicInteger();
    private static final AtomicReference<String> REQUEST = new AtomicReference<>();
    private static final AtomicReference<StubResponse> RESPONSE = new AtomicReference<>();
    private static final ExecutorService FLASK_REQUESTS = Executors.newCachedThreadPool();
    private static final HttpServer FLASK = startStub();

    @LocalServerPort private int port;
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private UserRepository users;
    @Autowired private CommunityRepository communities;
    @Autowired private CommunityMemberRepository members;
    @Autowired private PostRepository posts;
    @Autowired private BlogRepository blogs;
    @Autowired private NlpResultRepository results;
    @Autowired private AnalysisQueries analysisQueries;
    @Autowired private ChatMessageRepository messages;
    @Autowired private JwtService jwt;

    @DynamicPropertySource
    static void flaskProperties(DynamicPropertyRegistry properties) {
        properties.add("nlp.service.url", () -> "http://127.0.0.1:" + FLASK.getAddress().getPort() + "/predict");
        properties.add("nlp.service.allowed-predictions", () -> "synthetic-label");
        properties.add("nlp.service.read-timeout-ms", () -> 750);
        properties.add("nlp.service.max-input-characters", () -> 100);
    }

    @BeforeEach
    void resetStub() {
        CALLS.set(0);
        REQUEST.set(null);
        RESPONSE.set(new StubResponse(200, VALID_PREDICTION, 0));
    }

    @AfterAll
    static void closeStub() {
        FLASK.stop(0);
        FLASK_REQUESTS.shutdownNow();
    }

    @Test
    void liveHttpPreservesMissingResultStatus() throws Exception {
        User caller = user(Role.USER);
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/nlp/" + Long.MAX_VALUE))
                .header("Authorization", "Bearer " + jwt.generateToken(caller))
                .build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.discarding());
        assertEquals(404, response.statusCode());
    }

    @Test
    void analyzesStoredContentAndReturnsOnlyOwnerVerifiedResults() throws Exception {
        User owner = user(Role.USER);
        User member = user(Role.USER);
        User doctor = user(Role.DOCTOR);
        User admin = user(Role.ADMIN);
        Community community = community(doctor);
        join(community, owner);
        join(community, member);
        Post source = savePost(owner, community, "Synthetic persisted post", false);
        NlpResult legacy = results.save(NlpResult.builder().sourceId(source.getId())
                .contentType(NlpResult.ContentType.POST).userId(owner.getId()).communityId(community.getId())
                .analyzedText(source.getBody()).prediction("synthetic-label").confidenceScore(0.625).build());

        String body = analyze(owner, Map.of("sourceId", source.getId(), "userId", member.getId(),
                        "text", "Synthetic substituted text"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(owner.getId()))
                .andExpect(jsonPath("$.communityId").value(community.getId()))
                .andExpect(jsonPath("$.analyzedText").value(source.getBody()))
                .andExpect(jsonPath("$.prediction").value("synthetic-label"))
                .andReturn().getResponse().getContentAsString();
        long resultId = json.readTree(body).path("id").longValue();
        assertEquals(json.readTree(json.writeValueAsString(Map.of("text", source.getBody()))),
                json.readTree(REQUEST.get()));

        mvc.perform(auth(get("/api/nlp/{id}", resultId), owner)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/nlp/{id}", legacy.getId()), owner)).andExpect(status().isNotFound());
        for (String route : List.of("/api/nlp/user/" + owner.getId(),
                "/api/nlp/community/" + community.getId(), "/api/nlp/prediction/synthetic-label")) {
            mvc.perform(auth(get(route), owner)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(resultId));
        }
        for (User caller : List.of(member, doctor, admin)) {
            mvc.perform(auth(get("/api/nlp/{id}", resultId), caller)).andExpect(status().isNotFound());
            mvc.perform(auth(get("/api/nlp/user/{id}", owner.getId()), caller)).andExpect(status().isForbidden());
            mvc.perform(auth(get("/api/nlp/community/{id}", community.getId()), caller))
                    .andExpect(status().isOk()).andExpect(content().json("[]"));
            mvc.perform(auth(get("/api/nlp/prediction/synthetic-label"), caller))
                    .andExpect(status().isOk()).andExpect(content().json("[]"));
        }
        mvc.perform(auth(get("/api/doctors/{doctorId}/patients/{patientId}/analyses",
                doctor.getId(), owner.getId()), doctor)).andExpect(status().isForbidden());
        assertEquals(1, CALLS.get());
        assertTrue(results.existsById(legacy.getId()));

        Post memberSource = savePost(member, community, "Another member's persisted post", false);
        analyze(member, Map.of("sourceId", memberSource.getId())).andExpect(status().isOk());
        assertEquals(List.of(resultId), analysisQueries.summaries(owner::getEmail).stream()
                .map(AnalysisQueries.Summary::id).toList());
        assertEquals(new AnalysisQueries.CommunityAggregate(1, Map.of("synthetic-label", 1L)),
                analysisQueries.communityAggregate(owner::getEmail, community.getId()));

        NlpResult tampered = results.findById(resultId).orElseThrow();
        tampered.setUserId(member.getId());
        results.save(tampered);
        mvc.perform(auth(get("/api/nlp/{id}", resultId), member)).andExpect(status().isNotFound());
        assertTrue(analysisQueries.summaries(owner::getEmail).isEmpty());
        assertEquals(1, analysisQueries.summaries(member::getEmail).size());
        assertEquals(new AnalysisQueries.CommunityAggregate(1, Map.of("synthetic-label", 1L)),
                analysisQueries.communityAggregate(member::getEmail, community.getId()));
    }

    @Test
    void deniedNlpRequestsNeverReachFlaskOrWriteResults() throws Exception {
        User owner = user(Role.USER);
        User outsider = user(Role.USER);
        Community community = community(outsider);
        Community other = community(owner);
        Post source = savePost(owner, community, "Synthetic restricted text", false);
        Post deleted = savePost(owner, other, "Synthetic deleted text", true);
        Blog blog = blog(owner, community, "Synthetic network text");
        long before = results.count();

        mvc.perform(post("/api/nlp/analyze").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("sourceId", source.getId()))))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/nlp/user/{id}", owner.getId())).andExpect(status().isUnauthorized());
        analyze(outsider, Map.of("sourceId", source.getId(), "userId", owner.getId()))
                .andExpect(status().isForbidden());
        analyze(owner, Map.of("sourceId", source.getId())).andExpect(status().isForbidden());
        analyze(owner, Map.of("sourceId", blog.getId(), "contentType", "BLOG")).andExpect(status().isForbidden());
        join(community, owner);
        analyze(owner, Map.of("sourceId", source.getId(), "communityId", other.getId()))
                .andExpect(status().isForbidden());
        analyze(owner, Map.of("sourceId", deleted.getId())).andExpect(status().isNotFound());
        analyze(owner, Map.of("sourceId", Long.MAX_VALUE)).andExpect(status().isNotFound());
        analyze(owner, Map.of()).andExpect(status().isBadRequest());
        assertEquals(before, results.count());
        assertEquals(0, CALLS.get());
    }

    @Test
    void standaloneBlogUsesTheSameTextForFlaskAndStorageAtTheLengthLimit() throws Exception {
        User owner = user(Role.USER);
        String maxText = "a".repeat(99) + "😀";
        Blog valid = blog(owner, null, maxText);
        Blog tooLong = blog(owner, null, maxText + "b");
        long before = results.count();

        analyze(owner, Map.of("sourceId", valid.getId(), "contentType", "BLOG"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.analyzedText").value(maxText))
                .andExpect(jsonPath("$.communityId").doesNotExist());
        assertEquals(maxText, json.readTree(REQUEST.get()).path("text").textValue());
        analyze(owner, Map.of("sourceId", tooLong.getId(), "contentType", "BLOG"))
                .andExpect(status().isUnprocessableEntity());
        assertEquals(before + 1, results.count());
        assertEquals(1, CALLS.get());
    }

    @Test
    void sourceCreationCannotForgePostAuthorshipOrReplaceAnExistingSource() throws Exception {
        User owner = user(Role.USER);
        User caller = user(Role.USER);
        Community community = community(owner);
        join(community, caller);
        Post existingPost = savePost(owner, community, "Original post", false);
        Blog existingBlog = blog(owner, community, "Original blog");
        byte[] forgedPost = json.writeValueAsBytes(Map.of(
                "id", existingPost.getId(), "authorId", owner.getId(), "communityId", community.getId(),
                "title", "Synthetic new post", "body", "New post body"));
        MockMultipartFile part = new MockMultipartFile("dto", "post.json", "application/json", forgedPost);
        long postCount = posts.count();
        long blogCount = blogs.count();

        mvc.perform(multipart("/api/posts").file(part)).andExpect(status().isUnauthorized());
        assertEquals(postCount, posts.count());
        mvc.perform(auth(multipart("/api/posts").file(part), caller)).andExpect(status().isOk())
                .andExpect(jsonPath("$.authorId").value(caller.getId()));
        mvc.perform(auth(post("/api/blogs").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("id", existingBlog.getId(), "authorId", owner.getId(),
                        "title", "Synthetic new blog", "content", "New blog content"))), caller))
                .andExpect(status().isOk()).andExpect(jsonPath("$.authorId").value(caller.getId()));
        analyze(caller, Map.of("sourceId", existingPost.getId())).andExpect(status().isForbidden());
        analyze(caller, Map.of("sourceId", existingBlog.getId(), "contentType", "BLOG"))
                .andExpect(status().isForbidden());
        assertEquals("Original post", posts.findById(existingPost.getId()).orElseThrow().getBody());
        assertEquals("Original blog", blogs.findById(existingBlog.getId()).orElseThrow().getContent());
        assertEquals(postCount + 1, posts.count());
        assertEquals(blogCount + 1, blogs.count());
        assertEquals(0, CALLS.get());
    }

    @Test
    void invalidFlaskResponsesAndTimeoutDoNotPersistOrLogSensitiveContent(CapturedOutput output) throws Exception {
        User owner = user(Role.USER);
        String text = "synthetic-nlp-text-log-marker";
        Blog source = blog(owner, null, text);
        Map<String, Object> request = Map.of("sourceId", source.getId(), "contentType", "BLOG");
        String responseMarker = "synthetic-upstream-body-log-marker";
        long before = results.count();
        List<StubResponse> invalid = List.of(
                new StubResponse(200, "", 0),
                new StubResponse(200, "{" + responseMarker, 0),
                new StubResponse(200, " ".repeat(16384) + VALID_PREDICTION, 0),
                new StubResponse(500, " ".repeat(16384) + responseMarker, 0),
                new StubResponse(200, "[]", 0),
                new StubResponse(200, "{\"prediction\":\"synthetic-label\"}", 0),
                new StubResponse(200, "{\"prediction\":42,\"confidence\":0.1}", 0),
                new StubResponse(200, "{\"prediction\":\"unknown\",\"confidence\":0.1}", 0),
                new StubResponse(200, "{\"prediction\":\"synthetic-label\",\"confidence\":\"0.1\"}", 0),
                new StubResponse(200, predWithScore("1e400"), 0),
                new StubResponse(200, predWithScore("1.000000000000000001"), 0),
                new StubResponse(200, VALID_PREDICTION + "{}", 0),
                new StubResponse(200, VALID_PREDICTION.replace("0.625", "0.625,\"confidence\":0.5"), 0),
                new StubResponse(200, predWithScore("-0.1"), 0),
                new StubResponse(500, responseMarker, 0),
                new StubResponse(200, VALID_PREDICTION, 2000));
        for (StubResponse response : invalid) {
            RESPONSE.set(response);
            analyze(owner, request).andExpect(status().isBadGateway());
            assertEquals(before, results.count());
        }
        assertEquals(invalid.size(), CALLS.get());
        assertFalse(output.getAll().contains(text));
        assertFalse(output.getAll().contains(responseMarker));
    }

    @Test
    void chatUsesPrincipalAndRevokesReadAndWriteAccessAfterMembershipRemoval(CapturedOutput output) throws Exception {
        User creator = user(Role.USER);
        User member = user(Role.USER);
        User outsider = user(Role.USER);
        Community community = community(creator);
        join(community, member);
        String room = "community-" + community.getId();
        String message = "synthetic-chat-message-log-marker";
        String payload = json.writeValueAsString(Map.of("roomId", room, "message", message,
                "userId", outsider.getId(), "username", "Synthetic impersonation", "timestamp", Instant.EPOCH));
        long before = messages.count();
        String token = jwt.generateToken(member);

        mvc.perform(get("/api/chat/room/{room}", room)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/chat/community/{id}", community.getId())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/chat/user/{id}", member.getId())).andExpect(status().isUnauthorized());
        mvc.perform(chat(payload)).andExpect(status().isUnauthorized());
        mvc.perform(auth(chat(payload), outsider)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/chat/room/{room}", room), outsider)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/chat/community/{id}", community.getId()), outsider)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/chat/user/{id}", member.getId()), creator)).andExpect(status().isForbidden());
        assertEquals(before, messages.count());

        mvc.perform(chat(payload).header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(member.getId()))
                .andExpect(jsonPath("$.username").value(member.getDisplayUsername()))
                .andExpect(jsonPath("$.roomId").value(room))
                .andExpect(jsonPath("$.communityId").value(community.getId()));
        ChatMessage saved = messages.findByUserIdOrderByTimestampDesc(member.getId()).get(0);
        assertEquals(member.getDisplayUsername(), saved.getUsername());
        assertTrue(saved.getTimestamp().isAfter(Instant.EPOCH));
        assertEquals(room, saved.getRoomId());
        mvc.perform(auth(get("/api/chat/room/{room}", room), creator)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].message").value(message));
        mvc.perform(auth(get("/api/chat/user/{id}", member.getId()), member)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(auth(delete("/api/communities/{id}/members/{member}", community.getId(), member.getId()), creator))
                .andExpect(status().isOk());
        assertFalse(members.existsById_CommunityIdAndId_UserId(community.getId(), member.getId()));
        mvc.perform(auth(get("/api/chat/room/{room}", room), member)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/chat/community/{id}", community.getId()), member)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/chat/user/{id}", member.getId()), member))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(auth(chat(payload), member)).andExpect(status().isForbidden());
        assertEquals(before + 1, messages.count());
        assertEquals(0, CALLS.get());
        assertFalse(output.getAll().contains(message));
        assertFalse(output.getAll().contains(token));
    }

    @Test
    void chatRejectsInvalidRoomsAndFiltersLegacyRowsAcrossAllHistoryPaths() throws Exception {
        User owner = user(Role.USER);
        Community community = community(owner);
        Community other = community(owner);
        String room = "community-" + community.getId();
        saveMessage(owner, room, community.getId(), "visible");
        saveMessage(owner, room, other.getId(), "cross-associated");
        saveMessage(owner, room, null, "community-less");
        saveMessage(owner, "COMMUNITY-" + community.getId(), community.getId(), "case alias");
        saveMessage(owner, room + " ", community.getId(), "trailing alias");
        long before = messages.count();
        for (String alias : List.of("private-room", "community-0", "community-0" + community.getId(),
                "community-9223372036854775808", room + " ", "COMMUNITY-" + community.getId())) {
            mvc.perform(auth(chat(json.writeValueAsString(Map.of("roomId", alias, "message", "synthetic"))), owner))
                    .andExpect(status().isBadRequest());
            mvc.perform(auth(get("/api/chat/room/{room}", alias), owner)).andExpect(status().isBadRequest());
        }
        mvc.perform(auth(chat(json.writeValueAsString(Map.of("roomId", room,
                "communityId", other.getId(), "message", "synthetic"))), owner)).andExpect(status().isBadRequest());
        mvc.perform(auth(get("/api/chat/room/community-9223372036854775807"), owner))
                .andExpect(status().isForbidden());
        for (String route : List.of("/api/chat/room/" + room, "/api/chat/community/" + community.getId(),
                "/api/chat/user/" + owner.getId())) {
            mvc.perform(auth(get(route), owner)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].message").value("visible"));
        }
        assertEquals(before, messages.count());
        assertEquals(0, CALLS.get());
    }

    private static String predWithScore(String score) {
        return "{\"prediction\":\"synthetic-label\",\"confidence\":" + score + "}";
    }

    private User user(Role role) {
        String username = UUID.randomUUID().toString();
        return users.save(User.builder().username(username).email(username + "@example.test")
                .passwordHash("synthetic-unused-password-hash").role(role).status(UserStatus.ACTIVE).build());
    }

    private Community community(User creator) {
        return communities.save(Community.builder().name(UUID.randomUUID().toString()).createdById(creator.getId()).build());
    }

    private void join(Community community, User user) throws Exception {
        mvc.perform(auth(post("/api/communities/{id}/join", community.getId()), user)).andExpect(status().isOk());
    }

    private Post savePost(User author, Community community, String body, boolean deleted) {
        return posts.save(Post.builder().title("Synthetic post").authorId(author.getId()).community(community)
                .body(body).isDeleted(deleted).build());
    }

    private Blog blog(User author, Community community, String content) {
        return blogs.save(Blog.builder().title("Synthetic blog").authorId(author.getId()).community(community)
                .content(content).build());
    }

    private void saveMessage(User sender, String key, Long communityId, String text) {
        messages.save(ChatMessage.builder().roomId(key).communityId(communityId).message(text)
                .userId(sender.getId()).username(sender.getDisplayUsername()).timestamp(Instant.now()).build());
    }

    private ResultActions analyze(User user, Map<String, ?> fields) throws Exception {
        return mvc.perform(auth(post("/api/nlp/analyze").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(fields)), user));
    }

    private MockHttpServletRequestBuilder chat(String payload) {
        return post("/api/chat/message").contentType(MediaType.APPLICATION_JSON).content(payload);
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, User user) {
        return request.header("Authorization", "Bearer " + jwt.generateToken(user));
    }

    private static HttpServer startStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(FLASK_REQUESTS);
            server.createContext("/predict", exchange -> {
                try (exchange) {
                    REQUEST.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                    CALLS.incrementAndGet();
                    StubResponse response = RESPONSE.get();
                    if (response.delayMs() > 0) {
                        Thread.sleep(response.delayMs());
                    }
                    byte[] body = response.body().getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(response.status(), body.length > 16384 ? 0 : body.length);
                    exchange.getResponseBody().write(body);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not start Flask HTTP stub", ex);
        }
    }

    private record StubResponse(int status, String body, long delayMs) {
    }
}
