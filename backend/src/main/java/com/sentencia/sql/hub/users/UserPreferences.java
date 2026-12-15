package com.sentencia.sql.hub.users;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "user_preferences")
public class UserPreferences {

    public enum ProfileVisibility {
        PUBLIC, PRIVATE
    }

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false, length = 16)
    private String locale = "es-ES";

    @Column(nullable = false, length = 16)
    private String theme = "dark";

    @Column(name = "default_game_id")
    private String defaultGameId;

    @Enumerated(EnumType.STRING)
    @Column(name = "profile_visibility", nullable = false, length = 24)
    private ProfileVisibility profileVisibility = ProfileVisibility.PRIVATE;

    @Column(name = "notify_sync", nullable = false)
    private boolean notifySync = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> extras = Map.of();

    public static UserPreferences defaults(UUID userId) {
        UserPreferences prefs = new UserPreferences();
        prefs.userId = userId;
        return prefs;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public String getDefaultGameId() {
        return defaultGameId;
    }

    public void setDefaultGameId(String defaultGameId) {
        this.defaultGameId = defaultGameId;
    }

    public ProfileVisibility getProfileVisibility() {
        return profileVisibility;
    }

    public void setProfileVisibility(ProfileVisibility profileVisibility) {
        this.profileVisibility = profileVisibility;
    }

    public boolean isNotifySync() {
        return notifySync;
    }

    public void setNotifySync(boolean notifySync) {
        this.notifySync = notifySync;
    }

    public Map<String, Object> getExtras() {
        return extras;
    }

    public void setExtras(Map<String, Object> extras) {
        this.extras = extras;
    }
}
