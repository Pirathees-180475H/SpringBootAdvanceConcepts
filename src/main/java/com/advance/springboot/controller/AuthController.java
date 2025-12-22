package com.advance.springboot.controller;

import com.advance.springboot.dto.TestPasswordRequest;
import com.advance.springboot.entity.UserAuth;
import com.advance.springboot.repository.UserAuthRepository;
import com.advance.springboot.service.UserAuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    private final UserAuthService userAuthService;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserAuthService userAuthService, PasswordEncoder passwordEncoder) {
        this.userAuthService = userAuthService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    public String register(@RequestBody UserAuth user) {
        logger.info("AuthController: Register User");
        userAuthService.saveNewUser(user);
        return "User registered successfully";
    }

    @PostMapping("/secure/resources")
    public String secureResources() {
        logger.info("AuthController: secureResources");
        return "Accessed Successfully";
    }


    @PostMapping("/test-password")
    public String testPassword(@RequestBody TestPasswordRequest request) {
        logger.info("🧪 Testing password");
        String encoded = passwordEncoder.encode(request.getRawPassword());
        boolean matches = passwordEncoder.matches(request.getRawPassword(), request.getEncodedPassword());

        return String.format(
                "Raw Password: %s%n" +
                        "New Encoded: %s%n" +
                        "DB Encoded: %s%n" +
                        "Matches: %s",
                request.getRawPassword(),
                encoded,
                request.getEncodedPassword(),
                matches
        );
    }
}
