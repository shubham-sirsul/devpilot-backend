package com.devpilot.Backend.Controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devpilot.Backend.Models.Users;
import com.devpilot.Backend.Security.AppUserPrinciple;
import com.devpilot.Backend.Security.CurrentUser;
import com.devpilot.Backend.dtos.UserResponse;


@RestController
@RequestMapping("/api/auth")
public class AuthController {
	@Autowired
	private CurrentUser currentuser;
	
	@GetMapping("/login-url")
	public Map<String,String> loginurl(){
		return Map.of("url","/oauth2/authorization/github");
	}
	
	@GetMapping("/me")
	public ResponseEntity<UserResponse> me() {
	    AppUserPrinciple principal = currentuser.require();
	    Users user = principal.getUser();

	    return ResponseEntity.ok(new UserResponse(
	        user.getId(),
	        user.getGithubId(),
	        user.getGithubUsername(),
	        user.getDisplayName(),
	        user.getAvatarUrl()
	    ));
	}
	
}
