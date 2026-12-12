package com.pyqlens.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ConfigManager {
    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream input = ConfigManager.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (input != null) {
                PROPERTIES.load(input);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Unable to load config.properties", e);
        }
    }

    private ConfigManager() {
    }

    public static String get(String key, String defaultValue) {
        String systemValue = System.getProperty(key);
        if (systemValue != null && !systemValue.isBlank()) {
            return systemValue.trim();
        }

        String envKey = key.replace('.', '_').toUpperCase();
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isBlank()) {
            return envValue.trim();
        }

        String propValue = PROPERTIES.getProperty(key);
        if (propValue != null && !propValue.isBlank()) {
            return propValue.trim();
        }

        return defaultValue;
    }

    public static String getBaseUrl() {
        return get("baseUrl", "http://192.168.1.23:3000").replaceAll("/+$", "");
    }

    public static String getBrowser() {
        return get("browser", "chromium").toLowerCase();
    }

    public static boolean isHeadless() {
        boolean runningInCi = "true".equalsIgnoreCase(System.getenv("CI"))
                || System.getenv("JENKINS_HOME") != null
                || System.getenv("GITHUB_ACTIONS") != null;
        String override = System.getProperty("headless");
        if (override != null && !override.isBlank()) {
            return Boolean.parseBoolean(override.trim());
        }
        String propVal = PROPERTIES.getProperty("headless");
        if (propVal != null && !propVal.isBlank()) {
            return Boolean.parseBoolean(propVal.trim());
        }
        return runningInCi;
    }

    public static String getSupabaseUrl() {
        return get("supabaseUrl", "http://127.0.0.1:54321");
    }

    public static String getSupabaseAnonKey() {
        return get("supabaseAnonKey", "");
    }

    public static int getDefaultTimeoutMs() {
        return Integer.parseInt(get("timeoutMs", "15000"));
    }

    public static String getStudentEmail() {
        return get("studentEmail", "darshan.vishu@example.com");
    }

    public static String getStudentPassword() {
        return get("studentPassword", "StudentPassword@123");
    }

    public static String getAdminEmail() {
        return get("adminEmail", "admin@pyqlens.local");
    }

    public static String getAdminPassword() {
        return get("adminPassword", "AdminPassword@123");
    }
}