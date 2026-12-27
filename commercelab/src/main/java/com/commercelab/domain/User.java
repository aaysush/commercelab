package com.commercelab.domain;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public class User {

    private final String id;
    private final String email;
    private final Set<Role> roles = EnumSet.noneOf(Role.class);

    // Every user must start with at least one role, so we ask for it here.
    public User(String id, String email, Role firstRole) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Id must not be null or blank");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("Email must not be null, blank or missing '@'");
        }
        if (firstRole == null) {
            throw new IllegalArgumentException("A user needs at least one role");
        }

        this.id = id;
        this.email = email;
        this.roles.add(firstRole);
    }

    public void addRole(Role role) {

        if (role == null) {
            throw new IllegalArgumentException("Invalid role");
        }

        // A Set ignores duplicates, so adding the same role twice keeps one copy.
        roles.add(role);
    }

    public void removeRole(Role role) {

        if (role == null) {
            throw new IllegalArgumentException("Invalid role");
        }

        if (roles.contains(role) && roles.size() == 1) {
            throw new IllegalStateException("A user must keep at least one role");
        }

        roles.remove(role);
    }

    public boolean hasRole(Role role) {

        if (role == null) {
            throw new IllegalArgumentException("Invalid role");
        }

        return roles.contains(role);
    }

    // Read-only view: callers can look, but add/remove throws UnsupportedOperationException.
    public Set<Role> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    // Two users are the same person when their ids match.
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        User that = (User) other;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "User{id=" + id + ", email=" + email + ", roles=" + roles + "}";
    }
}
