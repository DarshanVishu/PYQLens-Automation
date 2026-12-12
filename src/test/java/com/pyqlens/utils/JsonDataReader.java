package com.pyqlens.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.CollectionType;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public final class JsonDataReader {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonDataReader() {
    }

    public static <T> T readJson(String resourcePath, Class<T> targetType) {
        String normalizedPath = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(normalizedPath)) {
            if (is == null) {
                throw new IllegalArgumentException("Test data resource not found on classpath: " + normalizedPath);
            }
            return MAPPER.readValue(is, targetType);
        } catch (IOException e) {
            throw new RuntimeException("Failed to parse JSON test data from: " + normalizedPath, e);
        }
    }

    public static <T> List<T> readJsonList(String resourcePath, Class<T> elementType) {
        String normalizedPath = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(normalizedPath)) {
            if (is == null) {
                throw new IllegalArgumentException("Test data resource not found on classpath: " + normalizedPath);
            }
            CollectionType listType = MAPPER.getTypeFactory().constructCollectionType(List.class, elementType);
            return MAPPER.readValue(is, listType);
        } catch (IOException e) {
            throw new RuntimeException("Failed to parse JSON list test data from: " + normalizedPath, e);
        }
    }

    public static JsonNode readTree(String resourcePath) {
        return readJson(resourcePath, JsonNode.class);
    }
}