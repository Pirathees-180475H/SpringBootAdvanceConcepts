package com.advance.springboot.utils;

import org.jspecify.annotations.Nullable;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

public class JWTAuthenticationProvider implements AuthenticationProvider {
    private JWTUtil jwtUtil;
    private UserDetailsService userDetailsService; //Only available bean is userAuthService

    public JWTAuthenticationProvider(JWTUtil jwtUtil, UserDetailsService userDetailsService) {
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
    }

    @Override
    public @Nullable Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String bearerToken = ((JwtAuthenticationToken) authentication).getToken();
        String userName= jwtUtil.validateAndExtractToken(bearerToken);
        if(userName==null){
            throw new BadCredentialsException("Invalid JWT Token");
        }
        UserDetails userDetails = userDetailsService.loadUserByUsername(userName);
        //in return, this is a obj with authenticated true, we can return our JwTAuthentication Token aswell by setting values
        return new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
    }

    @Override
    public boolean supports(Class<?> authentication) {
        //This agrees to support JWTAuthentication Token
        return JwtAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
