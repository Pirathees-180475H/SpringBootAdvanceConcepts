package com.advance.springboot.filters.securityFilters;

import com.advance.springboot.utils.JWTUtil;
import com.advance.springboot.utils.JwtAuthenticationToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class JWTRefreshFilter extends OncePerRequestFilter {
    private final AuthenticationManager authenticationManager;
    private final JWTUtil jwtUtil;

    public JWTRefreshFilter(AuthenticationManager authenticationManager, JWTUtil jwtUtil) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        if (!request.getRequestURI().startsWith("/refresh-token")) {
            filterChain.doFilter(request, response);
            return;
        }
        String refreshToken =extractRefreshToken(request);
        if(refreshToken == null){
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        JwtAuthenticationToken jwtAuthenticationToken = new JwtAuthenticationToken(refreshToken);
        Authentication authenticationResult = authenticationManager.authenticate(jwtAuthenticationToken);
        if(authenticationResult.isAuthenticated()){
            String newToken= jwtUtil.generateToken(authenticationResult.getName(),15);
            response.setHeader("Authorization", "Bearer "+newToken);
        }
    }

    private String extractRefreshToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String refreshToken = null;

        for (Cookie cookie : cookies) {
            if ("refresh-token".equals(cookie.getName())) {
                {
                    refreshToken = cookie.getValue();
                }
            }
        }
        return refreshToken;
    }
}
