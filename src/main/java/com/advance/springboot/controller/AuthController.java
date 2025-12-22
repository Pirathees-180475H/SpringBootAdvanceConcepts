package com.advance.springboot.controller;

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

    public AuthController(
            UserAuthService userAuthService) {
        this.userAuthService = userAuthService;
    }

    @PostMapping("/register")
    public String register(@RequestBody UserAuth user) {
        logger.info("AuthController: Register User");
        userAuthService.saveNewUser(user);
        return "User registered successfully";
    }
}
