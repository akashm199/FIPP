package com.facebook.poster;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Loads Graph API settings without embedding credentials in Java source. */
public record FacebookConfig(String graphApiVersion, String pageId, String pageAccessToken) {
    public static FacebookConfig load() throws IOException {
        Properties properties = new Properties();
        try (InputStream input = FacebookConfig.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (input != null) {
                properties.load(input);
            }
        }

        String externalConfig = System.getenv("FB_CONFIG_FILE");
        if (externalConfig != null && !externalConfig.isBlank()) {
            Path path = Path.of(externalConfig).toAbsolutePath().normalize();
            if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
                throw new IOException("FB_CONFIG_FILE does not point to a readable properties file.");
            }
            try (InputStream input = Files.newInputStream(path)) {
                properties.load(input);
            }
        }

        String version = setting("facebook.graph-api-version", "FB_GRAPH_API_VERSION", properties);
        String pageId = setting("facebook.page.id", "FB_PAGE_ID", properties);
        String token = setting("facebook.page.access-token", "FB_PAGE_ACCESS_TOKEN", properties);
        if (version.isBlank() || pageId.isBlank() || token.isBlank()) {
            throw new IllegalStateException("Configure the Graph API version, Page ID, and Page access token in application.properties or environment variables.");
        }
        if (!version.matches("v\\d+\\.\\d+")) {
            throw new IllegalStateException("facebook.graph-api-version must look like vNN.0 (for example, v23.0).");
        }
        if (!pageId.matches("[0-9]+")) {
            throw new IllegalStateException("facebook.page.id must contain only digits.");
        }
        return new FacebookConfig(version, pageId, token);
    }

    private static String setting(String propertyName, String envName, Properties properties) {
        String environmentValue = System.getenv(envName);
        if (environmentValue != null && !environmentValue.isBlank()) {
            return environmentValue.trim();
        }
        return properties.getProperty(propertyName, "").trim();
    }
}
