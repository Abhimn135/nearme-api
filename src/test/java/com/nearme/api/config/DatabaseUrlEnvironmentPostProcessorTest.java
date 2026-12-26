package com.nearme.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseUrlEnvironmentPostProcessorTest {

    private final DatabaseUrlEnvironmentPostProcessor processor =
            new DatabaseUrlEnvironmentPostProcessor();

    @Test
    void parsesNeonPostgresUrlAndStripsChannelBinding() {
        MockEnvironment env = new MockEnvironment().withProperty(
                "DATABASE_URL",
                "postgresql://alex:p%40ss%3A123@ep-cool.neon.tech/neondb?sslmode=require&channel_binding=require"
        );

        processor.postProcessEnvironment(env, new SpringApplication());

        assertEquals(
                "jdbc:postgresql://ep-cool.neon.tech:5432/neondb?sslmode=require",
                env.getProperty("spring.datasource.url")
        );
        assertEquals("alex", env.getProperty("spring.datasource.username"));
        assertEquals("p@ss:123", env.getProperty("spring.datasource.password"));
    }

    @Test
    void cleansJdbcUrlWithChannelBinding() {
        MockEnvironment env = new MockEnvironment().withProperty(
                "SPRING_DATASOURCE_URL",
                "jdbc:postgresql://ep-cool.neon.tech:5432/neondb?sslmode=require&channel_binding=require"
        );

        processor.postProcessEnvironment(env, new SpringApplication());

        assertEquals(
                "jdbc:postgresql://ep-cool.neon.tech:5432/neondb?sslmode=require",
                env.getProperty("spring.datasource.url")
        );
    }

    @Test
    void databaseUrlOverridesLocalhostDefaultFromApplicationYml() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/nearme")
                .withProperty(
                        "DATABASE_URL",
                        "postgresql://neondb_owner:secret@ep-demo.neon.tech/neondb?sslmode=require&channel_binding=require"
                );

        processor.postProcessEnvironment(env, new SpringApplication());

        assertEquals(
                "jdbc:postgresql://ep-demo.neon.tech:5432/neondb?sslmode=require",
                env.getProperty("spring.datasource.url")
        );
        assertEquals("neondb_owner", env.getProperty("spring.datasource.username"));
        assertEquals("secret", env.getProperty("spring.datasource.password"));
    }

    @Test
    void sanitizesQuotedAndPsqlPrefixedUrls() {
        MockEnvironment env = new MockEnvironment().withProperty(
                "DATABASE_URL",
                "psql 'postgresql://owner:pw@ep-test.neon.tech/neondb?sslmode=require&channel_binding=require'"
        );

        processor.postProcessEnvironment(env, new SpringApplication());

        assertEquals(
                "jdbc:postgresql://ep-test.neon.tech:5432/neondb?sslmode=require",
                env.getProperty("spring.datasource.url")
        );
        assertEquals("owner", env.getProperty("spring.datasource.username"));
        assertEquals("pw", env.getProperty("spring.datasource.password"));
    }

    @Test
    void convertsPostgresSchemeInSpringDatasourceUrl() {
        MockEnvironment env = new MockEnvironment().withProperty(
                "SPRING_DATASOURCE_URL",
                "postgres://bob:secret@db.example.com:6543/mydb?sslmode=require"
        );

        processor.postProcessEnvironment(env, new SpringApplication());

        assertEquals(
                "jdbc:postgresql://db.example.com:6543/mydb?sslmode=require",
                env.getProperty("spring.datasource.url")
        );
        assertEquals("bob", env.getProperty("spring.datasource.username"));
        assertEquals("secret", env.getProperty("spring.datasource.password"));
    }
}
