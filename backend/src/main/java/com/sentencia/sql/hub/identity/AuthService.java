package com.sentencia.sql.hub.identity;

import com.sentencia.sql.hub.identity.dto.AuthDtos.AuthResponse;
import com.sentencia.sql.hub.identity.dto.AuthDtos.LoginRequest;
import com.sentencia.sql.hub.identity.dto.AuthDtos.RegisterRequest;
import com.sentencia.sql.hub.infrastructure.config.VyraidProperties;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.infrastructure.security.JwtService;
import com.sentencia.sql.hub.users.User;
import com.sentencia.sql.hub.users.UserPreferences;
import com.sentencia.sql.hub.users.UserPreferencesRepository;
import com.sentencia.sql.hub.users.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository users;
    private final UserPreferencesRepository preferences;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final VyraidProperties properties;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository users,
                       UserPreferencesRepository preferences,
                       RefreshTokenRepository refreshTokens,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       VyraidProperties properties) {
        this.users = users;
        this.preferences = preferences;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("Ya existe una cuenta con ese correo.");
        }
        User user = new User();
        user.setEmail(email);
        user.setDisplayName(request.displayName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user = users.save(user);
        preferences.save(UserPreferences.defaults(user.getId()));
        return issue(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> ApiException.unauthorized("Credenciales no válidas."));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Credenciales no válidas.");
        }
        return issue(user);
    }

    @Transactional
    public AuthResponse refresh(String refreshToken) {
        RefreshToken stored = refreshTokens.findByTokenHash(hash(refreshToken))
                .orElseThrow(() -> ApiException.unauthorized("Sesión no válida."));
        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.unauthorized("Sesión caducada.");
        }
        stored.setRevoked(true);
        refreshTokens.save(stored);
        return issue(stored.getUser());
    }

    private AuthResponse issue(User user) {
        String access = jwtService.issueAccessToken(user.getId(), user.getEmail());
        String refresh = randomToken();
        RefreshToken entity = new RefreshToken();
        entity.setUser(user);
        entity.setTokenHash(hash(refresh));
        entity.setExpiresAt(Instant.now().plus(properties.getJwt().getRefreshTtl()));
        refreshTokens.save(entity);
        return new AuthResponse(user.getId(), user.getEmail(), user.getDisplayName(), access, refresh, jwtService.accessExpiry());
    }

    private String randomToken() {
        byte[] bytes = new byte[48];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public UUID requireUser(UUID userId) {
        return userId;
    }
}
