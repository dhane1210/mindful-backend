package com.project.mindful;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ActiveProfiles("integration-test")
@Import(MySqlTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest
class MindfulApplicationIT {

	@Autowired private JdbcTemplate jdbc;

	@Test
	void freshDatabaseContainsNoBusinessFixtures() {
		for (String table : new String[]{"users", "hospitals", "doctor_profiles", "doctor_badge_history",
				"doctor_hospitals", "availability_slots", "appointments", "communities", "community_members",
				"posts", "blog", "comments", "reactions", "chat_messages", "meetings", "meeting_attendees",
				"quiz_results", "nlp_results"}) {
			assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Long.class), table);
		}
	}

}
