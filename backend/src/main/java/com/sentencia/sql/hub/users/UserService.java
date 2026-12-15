package com.sentencia.sql.hub.users;

import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.users.dto.UserDtos.UpdatePreferencesRequest;
import com.sentencia.sql.hub.users.dto.UserDtos.UpdateProfileRequest;
import com.sentencia.sql.hub.users.dto.UserDtos.UserResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository users;
    private final UserPreferencesRepository preferences;

    public UserService(UserRepository users, UserPreferencesRepository preferences) {
        this.users = users;
        this.preferences = preferences;
    }

    @Transactional(readOnly = true)
    public UserResponse me(UUID userId) {
        User user = require(userId);
        UserPreferences prefs = preferences.findById(userId).orElseGet(() -> UserPreferences.defaults(userId));
        return UserResponse.from(user, prefs);
    }

    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = require(userId);
        if (request.displayName() != null) {
            user.setDisplayName(request.displayName().trim());
        }
        if (request.avatarUrl() != null) {
            user.setAvatarUrl(request.avatarUrl().isBlank() ? null : request.avatarUrl());
        }
        UserPreferences prefs = preferences.findById(userId).orElseGet(() -> UserPreferences.defaults(userId));
        return UserResponse.from(users.save(user), prefs);
    }

    @Transactional
    public UserResponse updatePreferences(UUID userId, UpdatePreferencesRequest request) {
        User user = require(userId);
        UserPreferences prefs = preferences.findById(userId).orElseGet(() -> UserPreferences.defaults(userId));
        if (request.locale() != null) {
            prefs.setLocale(request.locale());
        }
        if (request.theme() != null) {
            prefs.setTheme(request.theme());
        }
        if (request.defaultGameId() != null) {
            prefs.setDefaultGameId(request.defaultGameId().isBlank() ? null : request.defaultGameId());
        }
        if (request.profileVisibility() != null) {
            prefs.setProfileVisibility(UserPreferences.ProfileVisibility.valueOf(request.profileVisibility()));
        }
        if (request.notifySync() != null) {
            prefs.setNotifySync(request.notifySync());
        }
        return UserResponse.from(user, preferences.save(prefs));
    }

    public User require(UUID userId) {
        return users.findById(userId).orElseThrow(() -> ApiException.notFound("Usuario no encontrado."));
    }
}
