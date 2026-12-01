package com.examprep;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationInitializer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@Configuration
public class NeonDatabaseConfiguration {
    @Bean
    HikariDataSource dataSource(Environment environment) {
        String databaseUrl = environment.getProperty("DATABASE_URL");
        HikariConfig config = new HikariConfig();

        if (databaseUrl == null || databaseUrl.isBlank()) {
            config.setJdbcUrl(environment.getRequiredProperty("spring.datasource.url"));
            config.setUsername(environment.getRequiredProperty("spring.datasource.username"));
            config.setPassword(environment.getRequiredProperty("spring.datasource.password"));
        } else {
            ConnectionDetails details = parseConnectionString(databaseUrl);
            config.setJdbcUrl(details.jdbcUrl());
            config.setUsername(details.username());
            config.setPassword(details.password());
        }

        config.setPoolName("exam-taiyari-pool");
        return new HikariDataSource(config);
    }

    @Bean
    Flyway flyway(Environment environment, HikariDataSource dataSource) {
        String unpooledUrl = environment.getProperty("DATABASE_URL_UNPOOLED");
        DataSource migrationDataSource = dataSource;
        if (unpooledUrl != null && !unpooledUrl.isBlank()) {
            ConnectionDetails details = parseConnectionString(unpooledUrl);
            DriverManagerDataSource directDataSource = new DriverManagerDataSource();
            directDataSource.setUrl(details.jdbcUrl());
            directDataSource.setUsername(details.username());
            directDataSource.setPassword(details.password());
            migrationDataSource = directDataSource;
        }

        return Flyway.configure()
            .dataSource(migrationDataSource)
            .locations(environment.getProperty("spring.flyway.locations", "classpath:db/migration"))
            .load();
    }

    @Bean
    @ConditionalOnProperty(prefix = "spring.flyway", name = "enabled", havingValue = "true", matchIfMissing = true)
    FlywayMigrationInitializer flywayMigrationInitializer(Flyway flyway) {
        return new FlywayMigrationInitializer(flyway);
    }

    static ConnectionDetails parseConnectionString(String connectionString) {
        URI uri = URI.create(connectionString);
        if (!"postgresql".equals(uri.getScheme()) && !"postgres".equals(uri.getScheme())) {
            throw new IllegalArgumentException("DATABASE_URL must use the postgresql scheme");
        }
        if (uri.getHost() == null || uri.getRawPath() == null || uri.getRawPath().length() < 2) {
            throw new IllegalArgumentException("DATABASE_URL must include a host and database name");
        }

        StringBuilder jdbcUrl = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
        if (uri.getPort() >= 0) {
            jdbcUrl.append(':').append(uri.getPort());
        }
        jdbcUrl.append(uri.getRawPath());
        if (uri.getRawQuery() != null) {
            jdbcUrl.append('?').append(uri.getRawQuery());
        }

        String rawUserInfo = uri.getRawUserInfo();
        if (rawUserInfo == null) {
            throw new IllegalArgumentException("DATABASE_URL must include a username and password");
        }
        int separator = rawUserInfo.indexOf(':');
        if (separator < 1) {
            throw new IllegalArgumentException("DATABASE_URL must include a username and password");
        }
        return new ConnectionDetails(
            jdbcUrl.toString(),
            decodeUserInfo(rawUserInfo.substring(0, separator)),
            decodeUserInfo(rawUserInfo.substring(separator + 1))
        );
    }

    private static String decodeUserInfo(String value) {
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    record ConnectionDetails(String jdbcUrl, String username, String password) {
    }
}
