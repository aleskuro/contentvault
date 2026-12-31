package com.contentvault.model;

/** A user's place in a workspace. */
public record Member(int userId, String name, String email, Role role) {
}
