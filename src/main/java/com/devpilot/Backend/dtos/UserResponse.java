package com.devpilot.Backend.dtos;

import java.util.UUID;

public record UserResponse(
		UUID id,
		long githubid,
		String githubUsername,
		String displayName,
		String avatarUrl
		)
{

	
	public UserResponse(UUID id, long githubid , String githubUsername, String displayName, String avatarUrl) {
        this.id = id;
        this.githubid = githubid;
        this.githubUsername = githubUsername;
        this.displayName = displayName;
        this.avatarUrl = avatarUrl;
    }

}
