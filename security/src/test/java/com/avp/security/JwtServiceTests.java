package com.avp.security;

import com.avp.security.config.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTests {
    @Test
    void signsTokensWithConfiguredKeyAndRejectsOldKey() {
        var user = User.withUsername("test@example.test").password("unused").authorities("USER").build();
        var service = new JwtService(Base64.getEncoder().encodeToString(new byte[32]));
        byte[] otherKey = new byte[32];
        otherKey[0] = 1;
        var other = new JwtService(Base64.getEncoder().encodeToString(otherKey));
        String token = service.generateToken(user);
        assertTrue(service.isTokenValid(token, user));
        assertThrows(io.jsonwebtoken.security.SignatureException.class, () -> other.extractUsername(token));
    }

    @Test
    void refusesWeakSigningKeys() {
        assertThrows(io.jsonwebtoken.security.WeakKeyException.class,
                () -> new JwtService(Base64.getEncoder().encodeToString(new byte[8])));
    }
}
