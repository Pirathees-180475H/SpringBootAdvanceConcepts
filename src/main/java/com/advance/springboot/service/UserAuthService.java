package com.advance.springboot.service;

import com.advance.springboot.entity.UserAuth;
import com.advance.springboot.repository.UserAuthRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserAuthService  implements UserDetailsService {
    //user details service is the one springboot security used to manage security user

    @Autowired
    private UserAuthRepository userAuthRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Optional<UserAuth> userAuth = userAuthRepository.findByUsername(username);
        if(userAuth.isEmpty()){
            return  null;
        }else{
            return userAuth.get();
        }
    }

    public void saveNewUser(UserAuth user){
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole("ROLE_USER");
        user.setEnabled(true);
        userAuthRepository.save(user);
        userAuthRepository.save(user);
    }
}
