package com.advance.springboot.service;

import com.advance.springboot.componets.User;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    public User addUser(String firstName, String lastName) {
        User newUser = new User();
        return newUser;
    }
}
