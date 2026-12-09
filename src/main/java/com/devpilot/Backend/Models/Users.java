package com.devpilot.Backend.Models;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.AnyDiscriminatorImplicitValues.Strategy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Users {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	@Column(name ="github_id",unique=true,nullable=false)
	private long githubId;
	
	@Column(name="github_username",unique=true,nullable=false,length=100)
	private String githubUsername;
	
	@Column(name="display_Name", unique=true,nullable=false)
	private String displayName;
	
	@Column(name="avatar_url",length=500)
	private String avatarUrl;
	
	@Column(name="access_token",length=500)
	private String accessToken;
	
	@Column(name="token_Scopes",length=500)
	private String tokenScopes;
	
	@Column(nullable=false,updatable = false)
	private Instant createdAt;
	
	
	//@PrePersist is a lifecycle hook that tells Hibernate: "Run this exact method right before you insert this row into the database table."
	@PrePersist
	void onCreate() {
		if(createdAt ==null) {
			createdAt = Instant.now();
		}
	}
	
}
