package com.project.mindful;

import com.project.mindful.scheduling.internal.dtos.HospitalDto;
import com.project.mindful.scheduling.internal.services.HospitalService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("integration-test")
@Import({MySqlTestConfiguration.class, HospitalDirectoryCacheIT.RedisConfiguration.class})
@DirtiesContext
@SpringBootTest(properties = {"mindful.hospital-cache.enabled=true", "mindful.hospital-cache.ttl=10s",
        "spring.jpa.properties.hibernate.generate_statistics=true"})
class HospitalDirectoryCacheIT {

    private static final String KEY = "mindful:scheduling:hospital-directory:v1::all";

    @TestConfiguration(proxyBeanMethods = false)
    static class RedisConfiguration {
        @Bean
        @ServiceConnection(name = "redis")
        GenericContainer<?> redisContainer() {
            return new GenericContainer<>("redis:7.4-alpine").withExposedPorts(6379);
        }
    }

    @Autowired GenericContainer<?> redisContainer;
    @Autowired HospitalService hospitals;
    @Autowired EntityManagerFactory entities;
    @Autowired PlatformTransactionManager transactions;
    @Autowired StringRedisTemplate redis;

    @Test
    void directoryHitsRedisAndRefreshesAfterCommittedWritesBeforeFallingBackToMysql() {
        var statistics = entities.unwrap(SessionFactory.class).getStatistics();
        long before = statistics.getPrepareStatementCount();
        var initial = hospitals.getAllHospitals();
        assertThat(statistics.getPrepareStatementCount() - before).isEqualTo(1);
        assertThat(hospitals.getAllHospitals()).isEqualTo(initial);
        assertThat(statistics.getPrepareStatementCount() - before).isEqualTo(1);
        assertThat(redis.getExpire(KEY)).isBetween(1L, 10L);

        var template = new TransactionTemplate(transactions);
        template.executeWithoutResult(status -> {
            hospitals.createHospital(hospital(null, "Rolled back"));
            assertThat(redis.hasKey(KEY)).isTrue();
            status.setRollbackOnly();
        });
        assertThat(redis.hasKey(KEY)).isTrue();
        assertThat(hospitals.getAllHospitals()).isEqualTo(initial);

        var created = template.execute(status -> {
            var result = hospitals.createHospital(hospital(null, "Created"));
            assertThat(redis.hasKey(KEY)).isTrue();
            return result;
        });
        assertThat(redis.hasKey(KEY)).isFalse();
        assertThat(hospitals.getAllHospitals()).contains(created);

        var updated = hospitals.updateHospital(created.getId(), hospital(created.getId(), "Updated"));
        assertThat(hospitals.getAllHospitals()).contains(updated).doesNotContain(created);
        hospitals.deleteHospital(created.getId());
        assertThat(hospitals.getAllHospitals()).isEqualTo(initial);

        assertThat(redis.expire(KEY, Duration.ZERO)).isTrue();
        before = statistics.getPrepareStatementCount();
        assertThat(hospitals.getAllHospitals()).isEqualTo(initial);
        assertThat(statistics.getPrepareStatementCount() - before).isEqualTo(1);

        redisContainer.stop();
        var duringOutage = hospitals.createHospital(hospital(null, "During outage"));
        before = statistics.getPrepareStatementCount();
        assertThat(hospitals.getAllHospitals()).contains(duringOutage);
        assertThat(statistics.getPrepareStatementCount() - before).isEqualTo(1);
    }

    private HospitalDto hospital(Long id, String name) {
        return new HospitalDto(id, name, "Test address", "555-0100", "https://example.test");
    }
}
