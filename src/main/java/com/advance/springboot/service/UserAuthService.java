package com.advance.springboot.service;

import com.advance.springboot.entity.UserAuth;
import com.advance.springboot.repository.UserAuthRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


@Service
public class UserAuthService  implements UserDetailsService {
    //user details service is the one springboot security used to manage security user
    private static final Logger logger = LoggerFactory.getLogger(UserAuthService.class);

    @Autowired
    private UserAuthRepository userAuthRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        logger.info("🔍 Loading user: {}", username);
        UserAuth user = userAuthRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        logger.info("✅ Found user: {}", user.getUsername());
        logger.info("📝 Password from DB: {}", user.getPassword());
        logger.info("🔐 Enabled: {}", user.isEnabled());
        logger.info("👤 Role: {}", user.getRole());
        logger.info("🎫 Authorities: {}", user.getAuthorities());
        return user;
    }


    public void saveNewUser(UserAuth user) {
        logger.info("💾 Saving new user: {}", user.getUsername());
        logger.info("📏 Raw password: {}", user.getPassword());
        // Encode the password
        String encodedPassword = passwordEncoder.encode(user.getPassword());
        user.setPassword(encodedPassword);
        logger.info("🔒 Encoded password: {}", encodedPassword);
        user.setRole("ROLE_USER");
        user.setEnabled(true);
        userAuthRepository.save(user);
        logger.info("✅ User saved successfully");
    }
}
