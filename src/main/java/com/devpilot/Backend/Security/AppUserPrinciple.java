package com.devpilot.Backend.Security;


import com.devpilot.Backend.Models.Users;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.io.Serializable;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;

@Getter
public class AppUserPrinciple implements OAuth2User, Serializable {

    // 1. Declare the field so it can be stored and returned
    private final Users user;

    private final UUID id;
    private final long githubId;
    private final String username;
    private final String displayName;
    private final String avatarUrl;
    private final Map<String, Object> attributes;
    private final Collection<? extends GrantedAuthority> authorities;

    public AppUserPrinciple(Users user, Map<String, Object> attributes) {
        // 2. Assign the passed-in entity
        this.user = user;

        this.id = user.getId();
        this.githubId = user.getGithubId();
        this.username = user.getGithubUsername();
        this.displayName = user.getDisplayName();
        this.avatarUrl = user.getAvatarUrl();
        this.attributes = attributes != null ? attributes : Collections.emptyMap();
        this.authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getName() {
        return username;
    }

    // 3. Return this.user (singular, matching the declared field)
    public Users getUser() {
        return this.user;
    }
}