package com.jobconnect.model;

import java.io.Serializable;

/**
 * Lightweight, safe representation of the logged-in user stored in HttpSession.
 * Intentionally excludes sensitive fields such as passwordHash.
 */
public class SessionUser implements Serializable {

    private final long id;
    private final String fullName;
    private final String email;
    private final Role role;

    public SessionUser(long id, String fullName, String email, Role role) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
    }

    public long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }
}
