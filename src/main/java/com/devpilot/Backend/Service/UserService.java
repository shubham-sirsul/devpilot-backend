package com.devpilot.Backend.Service;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Service;

import com.devpilot.Backend.Models.Users;
import com.devpilot.Backend.Repositary.UserRepo;

import io.swagger.v3.oas.annotations.servers.Server;
import jakarta.transaction.Transactional;

@Service
public class UserService {

	@Autowired
	private UserRepo repo;
	
	@Autowired
	private TextEncryptor textencryptor; // it helps to encrypt and decrypt string  
	
	@Transactional
	public Users requiredById(UUID id) {
		return repo.findById(id).orElseThrow(()-> new IllegalArgumentException("User not found"));
	}
	
	public String decryptAccessToken(Users user) {
		return textencryptor.decrypt(user.getAccessToken());
	}

	@Transactional
    public Users upsertFromGithub(Map<String, Object> attributes, String AccessToken, String scopes) {
        long githubId = ((Number) attributes.get("id")).longValue();
        String username = (String) attributes.get("login");

        String displayNameCandidate = (String) attributes.get("name");
        String displayName = (displayNameCandidate != null && !displayNameCandidate.isBlank())
                ? displayNameCandidate
                : username;

        String avatarUrl = (String) attributes.get("avatar_url");
        String encryptedToken = textencryptor.encrypt(AccessToken);
        String tokenScopes = (scopes != null && !scopes.isEmpty()) ? String.join(",", scopes) : null;

        Users user = repo.findByGithubId(githubId)
                .map(existing -> {
                    existing.setGithubUsername(username);
                    existing.setDisplayName(displayName);
                    existing.setAvatarUrl(avatarUrl);
                    existing.setAccessToken(encryptedToken);
                    existing.setTokenScopes(tokenScopes);
                    return existing;
                })
                .orElseGet(() -> Users.builder()
                        .githubId(githubId)
                        .githubUsername(username)
                        .displayName(displayName)
                        .avatarUrl(avatarUrl)
                        .accessToken(encryptedToken)
                        .tokenScopes(tokenScopes)
                        .build());

        return repo.save(user);
    }
}
