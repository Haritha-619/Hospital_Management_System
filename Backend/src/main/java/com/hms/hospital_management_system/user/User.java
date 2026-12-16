package com.hms.hospital_management_system.user;

import com.hms.hospital_management_system.common.BaseDocument;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "users")
public class User extends BaseDocument {

    private String username;
    private String passwordHash;
    private Role role;
    private boolean enabled = true;

    public User() {
    }

    public User(
            String username,
            String passwordHash,
            Role role
    ) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.enabled = true;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }
}