package com.devpilot.Backend.Config;

import org.aspectj.lang.annotation.RequiredTypes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;

import com.devpilot.Backend.Security.GitHubOAuth2UserService;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {
	
	
	private final GitHubOAuth2UserService gitHubOAuth2UserService;
	
	@Bean
	public SecurityFilterChain securityfilterchain(HttpSecurity http, AuthenticationSuccessHandler oauth2SuccessHandler,AuthenticationFailureHandler oauth2FailureHandler) throws Exception{
	return http
			.cors(Customizer.withDefaults())
			.csrf(csrf ->csrf.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
			.authorizeHttpRequests(auth->auth
											.requestMatchers("/api/auyh/login-url",
																	"/oauth2/**",
																	"/error")
											.permitAll()
											.requestMatchers(HttpMethod.OPTIONS,"/**").permitAll()
											.requestMatchers("/api/**").authenticated()
											.anyRequest()
											.permitAll())
											.exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
											// OAuth2 Login with your custom UserService
											.oauth2Login(oauth -> oauth // oauth is cofiguration object 
												    .userInfoEndpoint(userInfo -> userInfo
												        .userService(gitHubOAuth2UserService) //This tells Spring:
//												        "When you need to load the GitHub user's information, use my GitHubOAuth2UserService."
												    )
												    .successHandler(oauth2SuccessHandler)
												    .failureHandler(oauth2FailureHandler)
												)
												.logout(logout -> logout
												    .logoutUrl("/api/auth/logout")
												    .logoutSuccessHandler((request, response, authentication) ->
												        response.setStatus(HttpStatus.NO_CONTENT.value())
												    )
												    .invalidateHttpSession(true)
												    .clearAuthentication(true)
												    .deleteCookies("DEVPILOT_SESSION")
												)
												.build();	
	}
	
	@Bean
	AuthenticationSuccessHandler oauth2SuccessHandler(
//	By default, Spring Security will redirect the user to the original URL they were trying to access, or use its default success behavior.
	        @Value("${app.frontend-url}") String frontendUrl) {
	    SimpleUrlAuthenticationSuccessHandler handler = new SimpleUrlAuthenticationSuccessHandler();
	    handler.setDefaultTargetUrl(frontendUrl + "/auth/callback");
	    return handler;
	}

	@Bean
	AuthenticationFailureHandler oauth2FailureHandler(
			//generally redirecting to an error/login flow.
	        @Value("${app.frontend-url}") String frontendUrl) {
	    SimpleUrlAuthenticationFailureHandler handler = new SimpleUrlAuthenticationFailureHandler();
	    handler.setDefaultFailureUrl(frontendUrl + "/login?error=oauth_failed");
	    return handler;
	}
	
} 
