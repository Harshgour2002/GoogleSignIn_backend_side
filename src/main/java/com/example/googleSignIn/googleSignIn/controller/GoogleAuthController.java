package com.example.googleSignIn.googleSignIn.controller;


import com.example.googleSignIn.googleSignIn.DTO.AuthResponse;
import com.example.googleSignIn.googleSignIn.DTO.ErrorResponse;
import com.example.googleSignIn.googleSignIn.DTO.GoogleLoginRequest;
import com.example.googleSignIn.googleSignIn.entity.User;
import com.example.googleSignIn.googleSignIn.service.GoogleTokenVerifierService;
import com.example.googleSignIn.googleSignIn.service.JwtService;
import com.example.googleSignIn.googleSignIn.service.UserService;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class GoogleAuthController {

    @Autowired
    private GoogleTokenVerifierService tokenVerifier;

    @Autowired
    private UserService userService;

    @Autowired
    private JwtService jwtService;

    @GetMapping("/test")
    public String isWorking(){
        return "working fine";
    }

    @PostMapping("/google/signin")
    public ResponseEntity<?> googleSignIn(@RequestBody GoogleLoginRequest request) {

        System.out.println("1111111111111111111111 ="+request.getIdToken());

        try {
            // Validate request
            if (request.getIdToken() == null || request.getIdToken().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ErrorResponse("INVALID_REQUEST", "ID token is required"));
            }
            System.out.println("2222222222222222222222 ="+request.getIdToken());


            // Verify Google ID token
            GoogleIdToken.Payload payload = tokenVerifier.verifyToken(request.getIdToken());

            System.out.println("333333333333333333333 ="+request.getIdToken());

            // Extract user information
            String email = payload.getEmail();
            boolean emailVerified = payload.getEmailVerified();
            String name = (String) payload.get("name");
            String picture = (String) payload.get("picture");
            String googleId = payload.getSubject();

            System.out.println("4444444444444444444 ="+request.getIdToken());

            // Check if email is verified
            if (!emailVerified) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ErrorResponse("EMAIL_NOT_VERIFIED",
                                "Email address is not verified by Google"));
            }

            // Find or create user
            User user = userService.findOrCreateUser(email, name, picture, googleId);

            // Generate JWT token
            String jwtToken = jwtService.generateToken(user.getId(), email);

            // Return response
            AuthResponse response = new AuthResponse(
                    jwtToken,
                    user.getId(),
                    user.getEmail(),
                    user.getName(),
                    user.getPicture()
            );

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("INVALID_TOKEN",
                            "Google ID token is invalid or expired"));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("SERVER_ERROR",
                            "An error occurred during authentication: " + e.getMessage()));
        }
    }

    @GetMapping("/verify")
    public ResponseEntity<?> verifyToken(@RequestHeader("Authorization") String authHeader) {
        try {
            String token = authHeader.replace("Bearer ", "");

            if (jwtService.validateToken(token)) {
                String email = jwtService.getEmailFromToken(token);
                Long userId = jwtService.getUserIdFromToken(token);

                Map<String, Object> response = new HashMap<>();
                response.put("valid", true);
                response.put("email", email);
                response.put("userId", userId);

                return ResponseEntity.ok(response);
            }

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("INVALID_TOKEN", "Token is invalid or expired"));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("INVALID_TOKEN", "Token validation failed"));
        }
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "OK");
        response.put("message", "Google Sign-In API is running");
        return ResponseEntity.ok(response);
    }
}