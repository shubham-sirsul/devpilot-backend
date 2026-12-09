package com.devpilot.Backend.Models;

import java.time.Instant;
import java.util.UUID;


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
import lombok.RequiredArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Builder
public class ChatSession {
	@GeneratedValue(strategy =  GenerationType.UUID)
	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(name = "repository_id", nullable = false)
	private UUID repositoryId;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(name = "created_at", nullable =  false, updatable = false)
	private Instant createdAt;

	@PrePersist
	void onCreate() {
		if (createdAt == null) {
		createdAt = Instant.now();
		}

		if (title==null || title.isBlank()) {
				title = "New chat";
	}
}


}
