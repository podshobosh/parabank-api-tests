package com.podsho.parabank.utils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class ConfigReader {
    private static final Properties properties = new Properties();
    /** Values from the optional, gitignored .env file in the project root (see .env.example). */
    private static final Map<String, String> dotEnv = new HashMap<>();

    private ConfigReader() {
    }

    static {
        loadProperties();
        loadDotEnv();
    }

    private static void loadProperties() {
        try (InputStream in = ConfigReader.class.getClassLoader()
                .getResourceAsStream("config/config.properties")) {
            if (in == null) {
                throw new IllegalStateException("config/config.properties not found in class path");
            }
            properties.load(in);

        } catch (IOException e) {
            throw new RuntimeException("Failed to load classpath config/config.properties", e);
        }
    }

    /** Reads KEY=VALUE lines. Blank lines and lines starting with # are ignored. A missing file is fine. */
    private static void loadDotEnv() {
        Path file = Path.of(".env");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file)) {
                String trimmed = line.trim();
                int eq = trimmed.indexOf('=');
                if (trimmed.isEmpty() || trimmed.startsWith("#") || eq < 1) {
                    continue;
                }
                dotEnv.put(trimmed.substring(0, eq).trim(), trimmed.substring(eq + 1).trim());
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to read .env", e);
        }
    }

    public static String getProperty(String key) {
        return getProperty(key, null);
    }

    public static String getProperty(String key, String defaultValue) {
        String systemValue = System.getProperty(key);
        if (hasText(systemValue)) {
            return systemValue.trim();
        }

        String envKey = key.toUpperCase().replace('.', '_');
        String envValue = System.getenv(envKey);
        if (hasText(envValue)) {
            return envValue.trim();
        }

        String dotEnvValue = dotEnv.get(envKey);
        if (hasText(dotEnvValue)) {
            return dotEnvValue;
        }

        String fileValue = properties.getProperty(key);
        return hasText(fileValue) ? fileValue.trim() : defaultValue;
    }

    public static int getIntProperty(String key) {
        return getIntProperty(key, 0);
    }

    public static int getIntProperty(String key, int defaultValue) {
        String value = getProperty(key);
        if (!hasText(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("Invalid integer value for property: " + key + " = " + value, e);
        }
    }

    public static boolean getBooleanProperty(String key, boolean defaultValue) {
        String value = getProperty(key);
        return hasText(value) ? Boolean.parseBoolean(value.trim()) : defaultValue;
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
