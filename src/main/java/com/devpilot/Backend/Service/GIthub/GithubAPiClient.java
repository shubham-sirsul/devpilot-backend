package com.devpilot.Backend.Service.GIthub;

import java.lang.reflect.ParameterizedType;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GithubAPiClient { 
	// talk to  github apis and get gitbhub data 
	private static final String API_BASE = "https://api.github.com";
	
	public static ParameterizedTypeReference<List<Map<String,Object>>> List_MAP = new ParameterizedTypeReference<>() {};
	
	public static ParameterizedTypeReference<Map<String,Object>> MAP = new ParameterizedTypeReference<>() {
	};
	
		//RestClient is a Spring class for making HTTP requests to APIs.
		private final RestClient.Builder restClientBuilder;
		//RestClient is a Spring class used to make HTTP requests to another server/API.
	    private RestClient buildClient(String accessToken) {
	        return restClientBuilder
	                .baseUrl(API_BASE)//sets the GitHub API's base address.
	                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken) // sends the access token with requests.
	                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json") // specifies that we expect GitHub JSON.
	                .defaultHeader("X-GitHub-Api-Version", "2022-11-28") //specifies the GitHub API version.
	                .defaultHeader(HttpHeaders.USER_AGENT, "DevPilot-App") // identifies our application.
	                .build();
	    }
	
	    
//	    Fetches all repositories (public and private) belonging to or affiliated withthe authenticated user.
	    
//	    Map<String, Object> --> representing JSON with key-value pairs.
	    public List<Map<String, Object>> listUserRepos(String accessToken) { // divide repo in list of pages
	        RestClient client = buildClient(accessToken);
	        List<Map<String, Object>> allRepos = new ArrayList<>();
	        int page = 1;

	        // Paginates through up to 10 pages of repos (100 per page)
	        while (page <= 10) {
	            final int currentPage = page; // Required for lambda scope closure

	            List<Map<String, Object>> pageRepos = client.get()
	                    .uri(uriBuilder -> uriBuilder
	                            .path("/user/repos")
	                            .queryParam("per_page", 100)
	                            .queryParam("sort", "updated")
	                            .queryParam("affiliation", "owner,collaborator,organization_member")
	                            .queryParam("page", currentPage)
	                            .build())
	                    .retrieve()
	                    .body(List_MAP); // Reusable ParameterizedTypeReference constant

	            if (pageRepos == null || pageRepos.isEmpty()) {
	                break;
	            }

	            allRepos.addAll(pageRepos);

	            // If returned fewer than 100 repos, this was the last page
	            if (pageRepos.size() < 100) {
	                break;
	            }
	            page++;
	        }

	        return allRepos;
	    }
	    
	    public  Map<String, Object> getRepoTree(String accessToken, String owner, String repo, String branch) { //get files inside one repository
	        RestClient client = buildClient(accessToken);
	        // get user repoes and add in in list 
	        return client.get()  //I want to make an HTTP GET request. 
	                .uri("/repos/{owner}/{repo}/git/trees/{branch}?recursive=1", owner, repo, branch)
	                .retrieve() //Send the request and get the respons
	                .body(MAP); // "Convert the response JSON into Java object
	
	    }
	    
	    public String getFileContent(String accessToken, String owner, String repo, String path) {
//	    	Go to GitHub → get one file → decode its content → return the actual code as a String.
	        RestClient client = buildClient(accessToken);

	        Map<String, Object> body = (Map<String, Object>) client
	                .get()
	                .uri("/repos/{owner}/{repo}/contents/{path}", owner, repo, path)
	                .retrieve()
	                .body(MAP);

	        if (body == null) {
	            return null;
	        }

	        Object encoding = body.get("encoding");
	        Object content = body.get("content");

	        if (content == null) {
	            return null;
	        }

	        // GitHub returns Base64 encoded code containing whitespace/newlines
	        if ("base64".equals(String.valueOf(encoding))) {
	            String raw = String.valueOf(content).replaceAll("\\s", "");
	            return new String(Base64.getDecoder().decode(raw), StandardCharsets.UTF_8);
	        }

	        return String.valueOf(content);
	    }

}