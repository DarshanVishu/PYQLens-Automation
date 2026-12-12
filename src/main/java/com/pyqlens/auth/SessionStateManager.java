package com.pyqlens.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pyqlens.config.ConfigManager;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Base64;
import java.util.EnumMap;
import java.util.Map;

public final class SessionStateManager {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Map<UserRole, Object> LOCKS = new EnumMap<>(UserRole.class);
    private static final SupabaseAuthClient AUTH_CLIENT = new SupabaseAuthClient();

    static {
        for (UserRole role : UserRole.values()) {
            LOCKS.put(role, new Object());
        }
    }

    private SessionStateManager() {
    }

    public static Path getStorageStatePath(UserRole role) {
        if (role == null || role == UserRole.GUEST) {
            return null;
        }
        synchronized (LOCKS.get(role)) {
            Path targetFile = fileForRole(role);
            if (!isTokenValid(targetFile)) {
                try {
                    Files.createDirectories(targetFile.getParent());
                } catch (Exception e) {
                    throw new IllegalStateException("Unable to create auth directory: " + targetFile.getParent(), e);
                }
                AUTH_CLIENT.createStorageState(role, targetFile);
            }
            return targetFile;
        }
    }

    private static Path resolveAuthDir() {
        String customDir = ConfigManager.get("authDir", ".auth");
        return Paths.get(customDir);
    }

    private static String envTag() {
        try {
            URI uri = URI.create(ConfigManager.getBaseUrl());
            String host = uri.getHost() != null ? uri.getHost() : "default";
            int port = uri.getPort();
            String raw = port > 0 ? host + "_" + port : host;
            return raw.replaceAll("[^a-zA-Z0-9._-]", "_");
        } catch (Exception e) {
            return "default";
        }
    }

    private static Path fileForRole(UserRole role) {
        Path dir = resolveAuthDir();
        String suffix = envTag() + ".json";
        return switch (role) {
            case STUDENT -> dir.resolve("student-state-" + suffix);
            case SUPER_ADMIN -> dir.resolve("admin-state-" + suffix);
            case GUEST -> null;
        };
    }

    private static boolean isTokenValid(Path stateFile) {
        try {
            if (stateFile == null || !Files.exists(stateFile) || Files.size(stateFile) == 0) {
                return false;
            }
            JsonNode root = MAPPER.readTree(stateFile.toFile());
            for (JsonNode origin : root.path("origins")) {
                for (JsonNode item : origin.path("localStorage")) {
                    String rawVal = item.path("value").asText("");
                    String jwt = extractJwt(rawVal);
                    if (jwt != null) {
                        long expEpochSec = decodeJwtExpiry(jwt);
                        return Instant.now().getEpochSecond() < (expEpochSec - 60);
                    }
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String extractJwt(String rawVal) {
        if (rawVal.isBlank()) {
            return null;
        }
        try {
            JsonNode node = MAPPER.readTree(rawVal);
            String token = node.path("access_token").asText("");
            return token.isBlank() ? null : token;
        } catch (Exception e) {
            return rawVal.chars().filter(c -> c == '.').count() == 2 ? rawVal : null;
        }
    }

    private static long decodeJwtExpiry(String jwt) throws Exception {
        String[] parts = jwt.split("\\.");
        byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
        JsonNode payload = MAPPER.readTree(new String(decoded, StandardCharsets.UTF_8));
        return payload.path("exp").asLong(0L);
    }
}