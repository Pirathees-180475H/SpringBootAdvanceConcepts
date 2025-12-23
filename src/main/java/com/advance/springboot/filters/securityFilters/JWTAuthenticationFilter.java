package com.advance.springboot.filters.securityFilters;

import com.advance.springboot.dto.JwtLoginRequest;
import com.advance.springboot.utils.JWTUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

//Once per request filter is a filter which is run's once per a request
public class JWTAuthenticationFilter extends OncePerRequestFilter {

    private AuthenticationManager authenticationManager;

    private JWTUtil jwtUtil;

    public JWTAuthenticationFilter(AuthenticationManager authenticationManager, JWTUtil jwtUtil) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        //IF request not for Generate token return so request moved to other parts of filterChain
        //& no need controller, filters act before controller
        if (!request.getServletPath().equals("/generate-token")) {
            filterChain.doFilter(request, response);
            return;
        }

        ObjectMapper objectMapper = new ObjectMapper();
        JwtLoginRequest loginRequest = objectMapper.readValue(request.getInputStream(), JwtLoginRequest.class);

        //Creates UserNameAndPasswordAuthenticationToken(An Authenticate OBJ)
        //And Pass to DaoAuthenticationProvider-one of provider who validate handle user name and password
        //that will user userDetailsService and UserDetail Obj to validate user name and pwd
        //We reused user name and password validation form spring-security
        UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword());
        Authentication authenticationResult = authenticationManager.authenticate(authenticationToken);
        //Acuthentication manager->providerManager-> loop through list of providers -> choose DaoProviderManager

        if (authenticationResult != null && authenticationResult.isAuthenticated()) {
            //We are Generating token API server itself, typically external servers will do
            String jwtToken = jwtUtil.generateToken(loginRequest.getUsername(),15);
            response.setHeader("Authorization", "Bearer " + jwtToken);
        }
        //FilterChain end here since generate-token purpose is achived so no need to filterChain.doFilter(request, response);
    }

}
