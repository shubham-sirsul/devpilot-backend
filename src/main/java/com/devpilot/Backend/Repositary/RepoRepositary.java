package com.devpilot.Backend.Repositary;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;

import com.devpilot.Backend.Models.IndexStatus;
import com.devpilot.Backend.Models.Repository;
import com.devpilot.Backend.Service.UserService;
import com.devpilot.Backend.dtos.RepositoryResponse;

@Service
public interface RepoRepositary  extends JpaRepository<Repository, UUID>{
		// ✅ Correct
	// 1. List user's repositories ordered by name
	List<Repository> findByUserIdOrderByFullNameAsc(UUID userId);

	// 2. Find a specific repository by its internal ID and user ID
	Optional<Repository> findByIdAndUserId(UUID id, UUID userId);

	// 3. Find a repository by user ID and GitHub repository ID (for syncing)
	Optional<Repository> findByUserIdAndGithubRepoId(UUID userId, Long githubRepoId);
		 
	List<Repository> findAllByIndexStatus(IndexStatus indexStatus);
}
