package com.examprep;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NeonDatabaseConfigurationTest {
    @Test
    void convertsNeonPostgresUrlToJdbcAndDecodesCredentials() {
        NeonDatabaseConfiguration.ConnectionDetails details =
            NeonDatabaseConfiguration.parseConnectionString(
                "postgresql://exam%40user:p%3A%2Bss@db.example.test:5432/neondb?sslmode=require"
            );

        assertThat(details.jdbcUrl())
            .isEqualTo("jdbc:postgresql://db.example.test:5432/neondb?sslmode=require");
        assertThat(details.username()).isEqualTo("exam@user");
        assertThat(details.password()).isEqualTo("p:+ss");
    }

    @Test
    void rejectsNonPostgresDatabaseUrls() {
        assertThatThrownBy(() -> NeonDatabaseConfiguration.parseConnectionString("mysql://user:pass@host/db"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("DATABASE_URL must use the postgresql scheme");
    }
}
