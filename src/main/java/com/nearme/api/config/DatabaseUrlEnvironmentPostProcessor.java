package com.nearme.api.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Normalizes Neon/Render/Heroku-style postgres:// or postgresql:// connection strings
 * into Spring Boot JDBC properties before DataSource initialization.
 *
 * Supports:
 * - SPRING_DATASOURCE_URL set to jdbc:postgresql://... (strips unsupported channel_binding param)
 * - SPRING_DATASOURCE_URL set to postgres:// or postgresql:// (converts to JDBC + extracts credentials)
 * - DATABASE_URL_UNPOOLED or DATABASE_URL env var when SPRING_DATASOURCE_URL is not set
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String PROPERTY_SOURCE_NAME = "nearmeNormalizedDatabaseUrl";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String explicitSpringUrl = environment.getProperty("SPRING_DATASOURCE_URL");
        String fallbackUrl = firstNonBlank(
                environment.getProperty("DATABASE_URL_UNPOOLED"),
                environment.getProperty("DATABASE_URL")
        );

        String candidate = null;
        if (isPresent(explicitSpringUrl)) {
            candidate = explicitSpringUrl.trim();
        } else if (isPresent(fallbackUrl)) {
            candidate = fallbackUrl.trim();
        } else {
            String propertyUrl = environment.getProperty("spring.datasource.url");
            if (isPresent(propertyUrl) && propertyUrl.contains("channel_binding=")) {
                candidate = propertyUrl.trim();
            }
        }

        if (!isPresent(candidate)) {
            return;
        }

        Map<String, Object> overrides = new LinkedHashMap<>();
        if (candidate.startsWith("jdbc:postgresql://")) {
            String cleaned = cleanJdbcUrl(candidate);
            if (!cleaned.equals(candidate)) {
                overrides.put("spring.datasource.url", cleaned);
            }
        } else if (candidate.startsWith("postgres://") || candidate.startsWith("postgresql://")) {
            ParsedPostgresUrl parsed = parsePostgresUri(candidate);
            overrides.put("spring.datasource.url", parsed.jdbcUrl());
            if (isPresent(parsed.username())) {
                overrides.put("spring.datasource.username", parsed.username());
            }
            if (isPresent(parsed.password())) {
                overrides.put("spring.datasource.password", parsed.password());
            }
        }

        if (!overrides.isEmpty()) {
            environment.getPropertySources().addFirst(
                    new MapPropertySource(PROPERTY_SOURCE_NAME, overrides)
            );
        }
    }

    static ParsedPostgresUrl parsePostgresUri(String rawUrl) {
        URI uri = URI.create(rawUrl);
        String host = uri.getHost();
        if (!isPresent(host)) {
            throw new IllegalArgumentException("Invalid PostgreSQL URL: missing host");
        }
        int port = uri.getPort() > 0 ? uri.getPort() : 5432;
        String path = isPresent(uri.getRawPath()) ? uri.getRawPath() : "/postgres";
        String query = cleanQuery(uri.getRawQuery());

        String jdbcUrl = "jdbc:postgresql://" + host + ":" + port + path + (query.isEmpty() ? "" : "?" + query);

        String username = null;
        String password = null;
        String userInfo = uri.getRawUserInfo();
        if (isPresent(userInfo)) {
            int sep = userInfo.indexOf(':');
            if (sep >= 0) {
                username = urlDecode(userInfo.substring(0, sep));
                password = urlDecode(userInfo.substring(sep + 1));
            } else {
                username = urlDecode(userInfo);
            }
        }
        return new ParsedPostgresUrl(jdbcUrl, username, password);
    }

    static String cleanJdbcUrl(String jdbcUrl) {
        int qIdx = jdbcUrl.indexOf('?');
        if (qIdx < 0) {
            return jdbcUrl;
        }
        String base = jdbcUrl.substring(0, qIdx);
        String cleanedQuery = cleanQuery(jdbcUrl.substring(qIdx + 1));
        return cleanedQuery.isEmpty() ? base : base + "?" + cleanedQuery;
    }

    private static String cleanQuery(String rawQuery) {
        if (!isPresent(rawQuery)) {
            return "";
        }
        List<String> kept = new ArrayList<>();
        for (String param : rawQuery.split("&")) {
            if (param.isBlank()) {
                continue;
            }
            if (param.toLowerCase().startsWith("channel_binding=")) {
                continue;
            }
            kept.add(param);
        }
        return String.join("&", kept);
    }

    private static String urlDecode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (isPresent(v)) {
                return v;
            }
        }
        return null;
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }

    record ParsedPostgresUrl(String jdbcUrl, String username, String password) {
    }
}
