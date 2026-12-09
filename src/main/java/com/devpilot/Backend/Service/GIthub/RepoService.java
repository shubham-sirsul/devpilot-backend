package com.devpilot.Backend.Service.GIthub;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.devpilot.Backend.Exceptions.ResourceNotFoundException;
import com.devpilot.Backend.Models.Repository;
import com.devpilot.Backend.Models.Users;
import com.devpilot.Backend.Repositary.RepoRepositary;
import com.devpilot.Backend.Service.UserService;
import com.devpilot.Backend.dtos.IndexStatusResponse;
import com.devpilot.Backend.dtos.RepositoryResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RepoService {
	private final UserService userv;  // Finds the user and decrypts their GitHub token
	private final RepoRepositary rserv; //Reads and saves repository records in your database
	private  final GithubAPiClient githubapiclient; //Fetches repository information from GitHub
	
	@Transactional
	public List<RepositoryResponse> syncAndListRepo(UUID userid){
		Users user = userv.requiredById(userid); // find the user's record in your database.
		String toekn  = userv.decryptAccessToken(user); //decrypt the GitHub access token stored for that user, so it can be used to call GitHub
		List<Map<String,Object>> RemoteRepos = githubapiclient.listUserRepos(toekn); // fetch ll user reps 
		List<Repository> saved = new ArrayList<>();
		for (Map<String, Object> remote : RemoteRepos) {
		    Long githubRepoId = toLong(remote.get("id"));

		    Repository repo =rserv
		            .findByUserIdAndGithubRepoId(userid, githubRepoId) // find if repo exists in database 
		            .orElseGet(Repository::new); // or create new record

		    String fullName = remote.get("full_name") != null 
		            ? String.valueOf(remote.get("full_name")) 
		            : "";
		    String[] parts = fullName.contains("/") ? fullName.split("/", 2) : new String[0];

		    repo.setUserId(userid);
		    repo.setGithubRepoId(githubRepoId);

		    // Extract owner: prefer split fullName, fallback to owner.login map, then fallback to direct field
		    if (parts.length > 0 && !parts[0].isBlank()) {
		        repo.setOwner(parts[0]);
		    } else if (remote.get("owner") instanceof Map<?, ?> ownerMap && ownerMap.get("login") != null) {
		        repo.setOwner(String.valueOf(ownerMap.get("login")));
		    } else if (remote.get("owner") != null) {
		        repo.setOwner(String.valueOf(remote.get("owner")));
		    }
		    

		    // Extract repo name: prefer split fullName, fallback to direct "name"
		    if (parts.length > 1 && !parts[1].isBlank()) {
		        repo.setName(parts[1]);
		    } else if (remote.get("name") != null) {
		        repo.setName(String.valueOf(remote.get("name")));
		    }

		    repo.setFullName(fullName);
		    repo.setPrivate(Boolean.TRUE.equals(remote.get("private")));

		    repo.setDefaultBranch(remote.get("default_branch") != null
		            ? String.valueOf(remote.get("default_branch"))
		            : "main");

		    repo.setLanguage(remote.get("language") != null 
		            ? String.valueOf(remote.get("language")) 
		            : null);

		    repo.setHtmlUrl(remote.get("html_url") != null 
		            ? String.valueOf(remote.get("html_url")) 
		            : null);

		    repo.setDescription(remote.get("description") != null 
		            ? String.valueOf(remote.get("description")) 
		            : null);

		    repo.setUpdatedAt(Instant.now());

		    saved.add(rserv.save(repo));
		}

		return saved.stream()
				.sorted((a,b)-> a.getFullName().compareToIgnoreCase(b.getFullName()))
				.map(this::toResponse)
				.toList();
		
	}
	
	@Transactional(readOnly = true)
	public List<RepositoryResponse> listStored(UUID userId) {
	    return rserv.findByUserIdOrderByFullNameAsc(userId)
	    		.stream()
	            .map(this::toResponse)
	            .toList();
	}
	
	@Transactional(readOnly = true)
	public Repository requireOwned(UUID repoId, UUID userId) {
	    return rserv.findByIdAndUserId(repoId, userId)
	            .orElseThrow(() -> new  ResponseStatusException(HttpStatus.NOT_FOUND, "Repository not found"));
	}
	
	@Transactional(readOnly = true)
	public IndexStatusResponse status(UUID repoId, UUID userId) {
	    Repository repo = requireOwned(repoId, userId);

	    return new IndexStatusResponse(
	            repo.getId(),
	            repo.getIndexStatus(),
	            repo.getTotalFiles(),
	            repo.getProcessedFiles(),
	            repo.getChunkCount(),
	            repo.getIndexedAt(),
	            repo.getErrorMessage()
	    );
	}
	
	public RepositoryResponse toResponse(Repository repo) {
        return new RepositoryResponse(
                repo.getId(),
                repo.getGithubRepoId(),
                repo.getOwner(),
                repo.getName(),
                repo.getFullName(),
                repo.isPrivate(),
                repo.getDefaultBranch(),
                repo.getLanguage(),
                repo.getHtmlUrl(),
                repo.getDescription(),
                repo.getIndexStatus(),
                repo.getIndexedAt(),
                repo.getChunkCount(),
                repo.getTotalFiles(),
                repo.getProcessedFiles(),
                repo.getErrorMessage()
        );
	}	
	
	
	private static Long toLong(Object value) {
	    if (value == null) {
	        return null;
	    }
	    if (value instanceof Number number) {
	        return number.longValue();
	    }
	    try {
	        return Long.parseLong(String.valueOf(value).trim());
	    } catch (NumberFormatException e) {
	        return null;
	    }
	}
}
