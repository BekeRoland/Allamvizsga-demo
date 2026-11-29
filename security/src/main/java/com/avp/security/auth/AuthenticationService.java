package com.avp.security.auth;

import com.avp.security.config.JwtService;
import com.avp.security.email.EmailService;
import com.avp.security.email.PasswordResetToken;
import com.avp.security.email.VerificationToken;
import com.avp.security.model.Image;
import com.avp.security.repository.ImageRepository;
import com.avp.security.repository.PasswordResetTokenRepository;
import com.avp.security.repository.TokenRepository;
import com.avp.security.user.Role;
import com.avp.security.user.User;
import com.avp.security.user.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthenticationService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final ImageRepository imageRepository;
    private final EmailService emailService;
    private final TokenRepository tokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    @org.springframework.beans.factory.annotation.Value("${app.frontend-url}")
    private String frontendUrl;

    @Transactional
    public AuthenticationResponse register(RegisterRequest request) {
        var user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password((passwordEncoder.encode(request.getPassword())))
                .role(Role.USER)
                .enabled(false)
                .build();
        repository.save(user);

        String token = UUID.randomUUID().toString();
        VerificationToken verificationToken = VerificationToken.builder()
                .token(token)
                .user(user)
                .expiryDate(LocalDateTime.now().plusDays(1))
                .build();
        tokenRepository.save(verificationToken);

        String backendVerifyLink = frontendUrl.replaceAll("/+$", "") + "/verify.html?token=" + token;
        emailService.sendMail(
                user.getEmail(),
                "Email cím megerősítése",
                "Kedves " + user.getFirstName() + "!\n\n" +
                        "Kérjük, erősítsd meg az email címed a következő linken keresztül:\n" +
                        backendVerifyLink + "\n\n" +
                        "Üdvözlettel,\nAz alkalmazás csapata"
        );

        return AuthenticationResponse.builder()
                .token("Regisztráció sikeres! Kérlek erősítsd meg az email címedet.")
                .build();
    }

    @Transactional
    public String verifyToken(String token) {
        VerificationToken verificationToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Invalid token"));

        if (verificationToken.isExpired()) {
            throw new RuntimeException("Token expired");
        }

        User user = verificationToken.getUser();
        user.setEnabled(true);
        repository.save(user);

        tokenRepository.delete(verificationToken);

        return "Email cím sikeresen megerősítve!";
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );
        var user = repository.findByEmail(request.getEmail())
                .orElseThrow();

        if(!user.isEnabled()) {
            throw new RuntimeException("Email cím nincs megerősítve");
        }

        var jwtToken = jwtService.generateToken(user);
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .build();
    }

    @Transactional
    public AuthenticationResponse deleteAccount(AuthenticationRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        var user = repository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        repository.delete(user);

        return AuthenticationResponse.builder()
                .token("Account deleted successfully")
                .build();
    }



    public void changePassword(ChangePasswordRequest request, String email) {
        User user = repository.findByEmail(email)
                .orElseThrow(()-> new RuntimeException("User not found"));
        if(!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new RuntimeException("Old password does not match");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        repository.save(user);
    }


    @Transactional
    public void dataRequest(UpdateDataRequest request, String email){
        User user = repository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (request.getPhoneNumber() != null) {
            user.setPhoneNumber(request.getPhoneNumber().replaceAll("\\s+", ""));
        }

        if (request.getComment() != null) {
            user.setComment(request.getComment());
        }
    }



    public void imageRequest(MultipartFile file, Integer userId) {
        User user = repository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        try {
            Image existingImage = imageRepository.findByUserId(userId);
                    if(existingImage != null){
                        existingImage.setData(file.getBytes());
                        imageRepository.save(existingImage);
                    }
                    else
                    {
                        Image newImage = new Image();
                        newImage.setUser(user);
                        newImage.setData(file.getBytes());
                        imageRepository.save(newImage);
                    }

        } catch (IOException e) {
            throw new RuntimeException("Error saving image", e);
        }
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = repository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Ezzel az email címmel nem található felhasználó"));

        // Create reset token
        String token = UUID.randomUUID().toString();
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(token)
                .user(user)
                .expiryDate(LocalDateTime.now().plusHours(1)) // 1 hour expiry
                .build();
        passwordResetTokenRepository.save(resetToken);

        // Send email
        String resetLink = frontendUrl.replaceAll("/+$", "") + "/reset-password.html?token=" + token;
        emailService.sendMail(
                user.getEmail(),
                "Jelszó visszaállítás",
                "Kedves " + user.getFirstName() + "!\n\n" +
                        "Jelszó visszaállítási kérelmet kaptunk a fiókodhoz.\n\n" +
                        "Kattints a következő linkre a jelszavad visszaállításához:\n" +
                        resetLink + "\n\n" +
                        "Ez a link 1 órán keresztül érvényes.\n\n" +
                        "Ha nem te kérted ezt, figyelmen kívül hagyhatod ezt az emailt.\n\n" +
                        "Üdvözlettel,\nAz alkalmazás csapata"
        );
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(request.getToken())
                .orElseThrow(() -> new RuntimeException("Érvénytelen token"));

        if (resetToken.isExpired()) {
            throw new RuntimeException("A token lejárt. Kérj új jelszó visszaállítási linket!");
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        repository.save(user);

        // Delete used token
        passwordResetTokenRepository.delete(resetToken);
    }



}