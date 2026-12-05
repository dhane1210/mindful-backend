package com.project.mindful.config;

import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.sql.SQLException;

@Configuration(proxyBeanMethods = false)
@Profile("demo")
@ConditionalOnProperty(name = "mindful.demo.enabled", havingValue = "true")
class DemoConfiguration {

    @Bean
    static BeanPostProcessor demoDatabaseGuard(Environment environment) {
        if (!environment.getProperty("spring.flyway.enabled", Boolean.class, true)
                || environment.containsProperty("spring.flyway.url")
                || environment.containsProperty("spring.flyway.user")
                || environment.containsProperty("spring.flyway.password")
                || environment.containsProperty("spring.flyway.default-schema")
                || environment.containsProperty("spring.flyway.schemas")) {
            throw new BeanInitializationException("Demo requires Flyway to use the application datasource and catalog");
        }
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String name) {
                if (bean instanceof DataSource source) {
                    verifyDatabase(source);
                }
                return bean;
            }
        };
    }

    private static void verifyDatabase(DataSource source) {
        try (var connection = source.getConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT DATABASE(), CURRENT_USER()")) {
            String url = connection.getMetaData().getURL();
            if (url != null && url.matches("jdbc:mysql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/mindful_demo(?:\\?[^#]*)?")
                    && result.next() && "mindful_demo".equals(result.getString(1))
                    && result.getString(2).startsWith("mindful_demo@")) {
                return;
            }
        } catch (SQLException exception) {
            throw new BeanInitializationException("Could not verify the demo database", exception);
        }
        throw new BeanInitializationException("Demo requires the local mindful_demo catalog and account");
    }

    @Bean
    DemoDataLoader demoDataLoader(FlywayMigrationInitializer flyway, DemoFixtures fixtures,
                                  DataSource source, org.springframework.transaction.PlatformTransactionManager manager) {
        return new DemoDataLoader(source, manager, fixtures);
    }
}
