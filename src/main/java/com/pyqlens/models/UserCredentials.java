package com.pyqlens.models;

public record UserCredentials(
        String role,
        String email,
        String password,
        boolean valid
) {
    @Override
    public String toString() {
        return "role=" + role + " | email=" + email + " | valid=" + valid;
    }
}