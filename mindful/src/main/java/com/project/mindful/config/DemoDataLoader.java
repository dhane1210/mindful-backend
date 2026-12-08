package com.project.mindful.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

final class DemoDataLoader implements ApplicationRunner {
    private final DataSource source;
    private final TransactionTemplate transaction;
    private final DemoFixtures fixtures;

    DemoDataLoader(DataSource source, PlatformTransactionManager manager, DemoFixtures fixtures) {
        this.source = source;
        this.transaction = new TransactionTemplate(manager);
        this.transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        this.fixtures = fixtures;
    }

    @Override
    public void run(ApplicationArguments arguments) throws SQLException {
        // Keep this connection checked out until the separate JPA transaction finishes.
        try (Connection lock = source.getConnection()) {
            try {
                if (!lockOperation(lock, "SELECT GET_LOCK('mindful_demo:fixtures', 15)")) {
                    throw new IllegalStateException("Could not acquire the demo initialization lock");
                }
            } catch (SQLException exception) {
                lock.abort(Runnable::run);
                throw exception;
            }
            try {
                transaction.executeWithoutResult(status -> fixtures.insertIfAbsent());
            } finally {
                try {
                    if (!lockOperation(lock, "SELECT RELEASE_LOCK('mindful_demo:fixtures')")) {
                        throw new SQLException("Could not release the demo initialization lock");
                    }
                } catch (SQLException exception) {
                    lock.abort(Runnable::run);
                    throw exception;
                }
            }
        }
    }

    private boolean lockOperation(Connection connection, String sql) throws SQLException {
        try (var statement = connection.createStatement(); var result = statement.executeQuery(sql)) {
            return result.next() && result.getInt(1) == 1;
        }
    }
}
