package com.devpilot.Backend.Security;

import org.springframework.context.annotation.Bean;
import org.springframework.security.core.Authentication;
import  org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.devpilot.Backend.Exceptions.UnauthorizedException;



@Component
public class CurrentUser {

	
    public AppUserPrinciple require() { //  get the currently logged-in user
       Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !(auth.getPrincipal() instanceof AppUserPrinciple principal)) {
            throw new UnauthorizedException("Not authenticated");
        }

        return principal;
    }
}