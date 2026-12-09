package com.devpilot.Backend.Models;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(
	    name = "repositories",
	    uniqueConstraints = {
	        @UniqueConstraint(name = "uk_user_gh_repo", columnNames = {"user_id", "github_repo_id"})
	    }
	)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Repository {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "github_repo_id", nullable = false)
    private Long githubRepoId;

    @Column(nullable = false,length=100)
    private String owner;

    @Column(nullable = false,length = 100)
    private String name;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "is_private", nullable = false)
    private boolean isPrivate;

    @Column(name = "default_branch")
    private String defaultBranch;

    private String language;

    @Column(name = "html_url")
    private String htmlUrl;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "index_status", nullable = false)
    @Builder.Default
    private IndexStatus indexStatus = IndexStatus.FAILED;

    @Column(name = "indexed_at")
    private Instant indexedAt;

    @Column(name = "chunk_count")
    @Builder.Default
    private int chunkCount = 0;

    @Column(name = "total_files")
    @Builder.Default
    private int totalFiles = 0;

    @Column(name = "processed_files")
    @Builder.Default
    private int processedFiles = 0;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
    
    @PrePersist
    void onCreate() {
    	Instant now  = Instant.now();
    	if(createdAt==null) {
    		createdAt = now;
    	}
    	updatedAt = now;
    	if(indexStatus == null) {
    		indexStatus = indexStatus.PENDING;
    	}
    }
}
