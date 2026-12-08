package com.project.mindful.accounts.internal.config;

import com.project.mindful.accounts.internal.services.impl.UserDetailsServiceImpl;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtFilter jwtFilter;
    private final UserDetailsServiceImpl userDetailsService;

    private static final List<String> ALLOWED_ORIGINS = List.of(
            "http://localhost:5173",
            "http://localhost:5174",
            "http://localhost:5175",
            "http://localhost:5176",
            "http://localhost:5177",
            "http://localhost:5178",
            "http://localhost:5179",
            "http://localhost:5180"
    );

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/blogs/community/**").permitAll()
                        .requestMatchers("/api/doctors/*/patients/*/analyses").denyAll()
                        .requestMatchers(HttpMethod.POST, "/api/doctors/*/badge").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/doctors/*/recalculate-rank").hasAnyRole("DOCTOR", "ADMIN")
                        .requestMatchers("/api/doctors/*/stats", "/api/doctors/*/patients").hasRole("DOCTOR")
                        .requestMatchers(HttpMethod.GET, "/api/doctors/*", "/api/doctors/profile/*",
                                "/api/hospitals", "/api/hospitals/*").permitAll()
                        .requestMatchers(HttpMethod.HEAD, "/api/doctors/*", "/api/doctors/profile/*",
                                "/api/hospitals", "/api/hospitals/*").permitAll()
                        .requestMatchers("/api/hospitals", "/api/hospitals/**").hasRole("ADMIN")
                        .requestMatchers("/api/doctor-ranks/**").permitAll()
                        .requestMatchers("/api/meetings/*/attendees", "/api/meetings/*").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/meetings", "/api/meetings/**").authenticated()
                        .requestMatchers("/api/meetings/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/reactions/post/*/stats",
                                "/api/reactions/comment/*/stats").permitAll()
                        .requestMatchers("/api/reactions/**", "/api/comments/**").authenticated()
                        .requestMatchers("/uploads/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/appointments/availability",
                                "/api/appointments/doctor/*/hospitals").permitAll()
                        .requestMatchers("/api/appointments/**").authenticated()
                        .requestMatchers("/api/auth/register").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/communities/mine", "/api/communities/joined",
                                "/api/communities/*/members").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/communities", "/api/communities/**").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/communities/**").authenticated()
                        .requestMatchers("/api/communities/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/posts").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/posts/*").authenticated()
                        .requestMatchers("/api/posts/**").permitAll()
                        .requestMatchers("/api/chat/**", "/api/nlp/**").authenticated()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/user/**").hasRole("USER")
                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) ->
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized"))
                        .defaultAccessDeniedHandlerFor((request, response, exception) ->
                                        response.setStatus(HttpServletResponse.SC_FORBIDDEN),
                                new AntPathRequestMatcher("/api/admin/**")))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(ALLOWED_ORIGINS);
        configuration.setAllowedMethods(List.of("GET", "POST","PATCH", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L); // 1 hour

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
