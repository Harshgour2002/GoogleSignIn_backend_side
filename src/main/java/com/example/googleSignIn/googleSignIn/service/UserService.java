package com.example.googleSignIn.googleSignIn.service;


import com.example.googleSignIn.googleSignIn.entity.User;
import com.example.googleSignIn.googleSignIn.reposirotry.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    public User findOrCreateUser(String email, String name, String picture, String googleId) {
        return userRepository.findByEmail(email)
                .map(user -> {
                    // Update existing user
                    user.setName(name);
                    user.setPicture(picture);
                    user.setLastLogin(LocalDateTime.now());
                    return userRepository.save(user);
                })
                .orElseGet(() -> {
                    // Create new user
                    User newUser = new User();
                    newUser.setEmail(email);
                    newUser.setName(name);
                    newUser.setPicture(picture);
                    newUser.setGoogleId(googleId);
                    newUser.setCreatedAt(LocalDateTime.now());
                    newUser.setLastLogin(LocalDateTime.now());
                    return userRepository.save(newUser);
                });
    }
}