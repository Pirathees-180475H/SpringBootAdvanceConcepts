package com.advance.springboot.configs;

import com.advance.springboot.filters.securityFilters.JWTAuthenticationFilter;
import com.advance.springboot.filters.securityFilters.JWTRefreshFilter;
import com.advance.springboot.filters.securityFilters.JWTValidationFilter;
import com.advance.springboot.utils.JWTAuthenticationProvider;
import com.advance.springboot.utils.JWTUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Arrays;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    UserDetailsService userDetailsService;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    JWTUtil jwtUtil;

    //For FormBased,Basic this provides internally created, for JWT we need to create AuthenticationManager with providers
    @Bean
    public DaoAuthenticationProvider daoAuthenticationProvider() {
        DaoAuthenticationProvider daoAuthenticationProvider = new DaoAuthenticationProvider(userDetailsService);
        daoAuthenticationProvider.setPasswordEncoder(passwordEncoder);
        return daoAuthenticationProvider;
    }

    @Bean
    JWTAuthenticationProvider jwtAuthenticationProvider() {
        return new JWTAuthenticationProvider(jwtUtil, userDetailsService);
    }

    @Bean
    public AuthenticationManager authenticationManager() {
        //DAO Provider for UN PW validate in Login
        //JWT Authentication provider for validate following requests after Login
        return new ProviderManager(Arrays.asList(daoAuthenticationProvider(), jwtAuthenticationProvider()));
    }

    //@Bean - method name changed , this method for form-based/basic
    public SecurityFilterChain filterChainOld(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/register", "/auth/test-password").permitAll()
                        .requestMatchers("/secure/**").hasRole("ADMIN") //Authorization
                        .anyRequest().authenticated()
                )
                .formLogin(Customizer.withDefaults()); // DEFAULT ONE-for form based LOGIN (userName and pwd ->session login)
        //.httpBasic(Customizer.withDefaults()); // for basic Authentication (every request encoded username and pwd)
        //NOTE: This formLogin & httpBasic automatically creates AuthenticationManager & provider for us,for JWT we need to do manually
        return http.build();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        //Going to create an filter and attach to the chain
        JWTAuthenticationFilter jwtAuthenticationFilter = new JWTAuthenticationFilter(authenticationManager(), jwtUtil);
        JWTValidationFilter jwtvalidationFilter = new JWTValidationFilter(authenticationManager());
        JWTRefreshFilter jwtrefreshFilter = new JWTRefreshFilter(authenticationManager(), jwtUtil);
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/register", "/auth/test-password", "/generate-token").permitAll()
                        .requestMatchers("/secure/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(jwtvalidationFilter, jwtAuthenticationFilter.getClass())
                .addFilterAfter(jwtrefreshFilter, jwtvalidationFilter.getClass());
        return http.build();
    }
}
