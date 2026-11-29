package com.avp.security.auth;

import com.avp.security.model.Image;
import com.avp.security.repository.ImageRepository;
import com.avp.security.user.User;
import com.avp.security.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


@Controller
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor

public class AuthenticationController {

    private final AuthenticationService service;
    private final UserRepository userRepository;
    private final ImageRepository imageRepository;

    @PostMapping("/register")
    public ResponseEntity<AuthenticationResponse> register(
            @RequestBody RegisterRequest request
    ) {
        return ResponseEntity.ok(service.register(request));
    }

    @PostMapping("/authenticate")
    public ResponseEntity<AuthenticationResponse> authenticate(
            @RequestBody AuthenticationRequest request
    ) {
        return ResponseEntity.ok(service.authenticate(request));
    }

    @DeleteMapping("/delete-account")
    public ResponseEntity<?> deleteAccount(
            @RequestBody AuthenticationRequest request
    ) {
        AuthenticationResponse response = service.deleteAccount(request);
        return ResponseEntity.ok(response);
    }


    @GetMapping("/me")
    @ResponseBody
    public ResponseEntity<java.util.Map<String, Object>> getCurrentUser(
            @AuthenticationPrincipal User user
    ) {
        java.util.Map<String, Object> userInfo = new java.util.HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("firstName", user.getFirstName());
        userInfo.put("lastName", user.getLastName());
        userInfo.put("email", user.getEmail());
        userInfo.put("phoneNumber", user.getPhoneNumber());
        userInfo.put("comment", user.getComment());
        userInfo.put("role", user.getRole().name());
        return ResponseEntity.ok(userInfo);
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @RequestBody ChangePasswordRequest request,
            Authentication authentication
    ) {
        service.changePassword(request, authentication.getName());
        return ResponseEntity.ok("Jelszo sikeresen megvaltoztatva");
    }


    @PostMapping("/set-data")
    public ResponseEntity<?> setData(
            @RequestBody UpdateDataRequest request,
            Authentication authentication
    ) {
        service.dataRequest(request, authentication.getName());
        return ResponseEntity.ok("Adatok frissítve");
    }



    @PostMapping(value = "/set-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> requestImage(
            @RequestParam("profilePicture") MultipartFile file,
            Authentication authentication
    ) {
        String username = authentication.getName();
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        service.imageRequest(file, user.getId());

        return ResponseEntity.ok("Kép elmentve");
    }

    @GetMapping("/get-image")
    public ResponseEntity<byte[]> getImage(Authentication auth) {
        User user = userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Image img = imageRepository.findByUserId(user.getId());
                if(img == null) {
                    return ResponseEntity.notFound().build();
                }
                return ResponseEntity.ok()
                        .contentType(MediaType.IMAGE_JPEG)
                        .body(img.getData());
    }


    @GetMapping("/verify")
    @ResponseBody
    public ResponseEntity<String> verifyToken(@RequestParam("token") String token) {
        try {
            service.verifyToken(token);
            return ResponseEntity.ok("Email cím sikeresen megerősítve!");
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body("Hiba történt: " + ex.getMessage());
        }
    }


@PostMapping("/forgot-password")
    @ResponseBody
    public ResponseEntity<?> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        try {
            service.forgotPassword(request);
            return ResponseEntity.ok(new AuthenticationResponse("Email elküldve! Ellenőrizd a postafiókod."));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(new AuthenticationResponse(ex.getMessage()));
        }
    }

    @PostMapping("/reset-password")
    @ResponseBody
    public ResponseEntity<?> resetPassword(@RequestBody ResetPasswordRequest request) {
        try {
            service.resetPassword(request);
            return ResponseEntity.ok(new AuthenticationResponse("Jelszó sikeresen visszaállítva! Most már bejelentkezhetsz."));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(new AuthenticationResponse(ex.getMessage()));
        }
    }








}
