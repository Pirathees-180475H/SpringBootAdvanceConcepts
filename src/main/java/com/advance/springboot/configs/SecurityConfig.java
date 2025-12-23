package com.advance.springboot.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/register", "/auth/test-password").permitAll()
                        .requestMatchers("/secure/**").hasRole("ADMIN") //Authorization
                        .anyRequest().authenticated()
                )
                .formLogin(Customizer.withDefaults()); // DEFAULT ONE-for form based LOGIN (userName and pwd ->session login)
                //.httpBasic(Customizer.withDefaults()); // for basic Authentication (every request encoded username and pwd)

        return http.build();
    }
}
