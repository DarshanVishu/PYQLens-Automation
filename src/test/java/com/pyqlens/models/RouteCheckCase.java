package com.pyqlens.models;

public record RouteCheckCase(
        String path,
        String role,
        boolean allowed,
        String expectedRedirect
) {
}