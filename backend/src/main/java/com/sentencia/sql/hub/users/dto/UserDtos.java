package com.sentencia.sql.hub.users.dto;

import com.sentencia.sql.hub.users.User;
import com.sentencia.sql.hub.users.UserPreferences;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class UserDtos {

    private UserDtos() {
    }

    public record UserResponse(
            UUID id,
            String email,
            String displayName,
            String avatarUrl,
            Instant createdAt,
            PreferencesResponse preferences
    ) {
        public static UserResponse from(User user, UserPreferences preferences) {
            return new UserResponse(
                    user.getId(),
                    user.getEmail(),
                    user.getDisplayName(),
                    user.getAvatarUrl(),
                    user.getCreatedAt(),
                    PreferencesResponse.from(preferences)
            );
        }
    }

    public record PreferencesResponse(
            String locale,
            String theme,
            String defaultGameId,
            String profileVisibility,
            boolean notifySync
    ) {
        public static PreferencesResponse from(UserPreferences preferences) {
            if (preferences == null) {
                return new PreferencesResponse("es-ES", "dark", null, "PRIVATE", true);
            }
            return new PreferencesResponse(
                    preferences.getLocale(),
                    preferences.getTheme(),
                    preferences.getDefaultGameId(),
                    preferences.getProfileVisibility().name(),
                    preferences.isNotifySync()
            );
        }
    }

    public record UpdateProfileRequest(
            @Size(min = 3, max = 80) String displayName,
            @Size(max = 1024) String avatarUrl
    ) {
    }

    public record UpdatePreferencesRequest(
            String locale,
            String theme,
            String defaultGameId,
            String profileVisibility,
            Boolean notifySync
    ) {
    }
}
