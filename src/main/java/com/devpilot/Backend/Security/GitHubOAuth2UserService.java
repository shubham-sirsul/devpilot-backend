package com.devpilot.Backend.Security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import com.devpilot.Backend.Models.Users;
import com.devpilot.Backend.Service.UserService;

@Service
public class GitHubOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {
	
	@Autowired
	private UserService userservice;
	
	private DefaultOAuth2UserService delegate = new DefaultOAuth2UserService();
	

	@Override
	// tthese load user  get database user info + github userinfo  give it to  AppUserPrinciple
	// AppUserPrinciple -->  update old info with github current info or create new user in db
	public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
		
		OAuth2User githubuser = delegate.loadUser(userRequest); // get all information of user from github 
		String accessToken  = userRequest.getAccessToken().getTokenValue();
		String scopes = userRequest.getAccessToken().getScopes()!=null ? String.join(",",userRequest.getAccessToken().getScopes()) : "read:user,repo";
		
		//  then we send everything to userservice 
		Users users = userservice.upsertFromGithub(githubuser.getAttributes(),accessToken,scopes);
//		UserService then converts those into your application's Users entity and creates/updates the database record.
		return new AppUserPrinciple(users,githubuser.getAttributes());
		
		
	}
	
}
