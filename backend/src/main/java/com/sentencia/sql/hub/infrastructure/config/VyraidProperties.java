package com.sentencia.sql.hub.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@ConfigurationProperties(prefix = "vyraid")
public class VyraidProperties {

    private final Jwt jwt = new Jwt();
    private final Crypto crypto = new Crypto();
    private final Cors cors = new Cors();
    private final Sync sync = new Sync();
    private String frontendUrl = "http://localhost:4200";
    private String publicUrl = "http://localhost:8080";

    public Jwt getJwt() {
        return jwt;
    }

    public Crypto getCrypto() {
        return crypto;
    }

    public Cors getCors() {
        return cors;
    }

    public Sync getSync() {
        return sync;
    }

    public String getFrontendUrl() {
        return frontendUrl;
    }

    public void setFrontendUrl(String frontendUrl) {
        this.frontendUrl = frontendUrl;
    }

    public String getPublicUrl() {
        return publicUrl;
    }

    public void setPublicUrl(String publicUrl) {
        this.publicUrl = publicUrl;
    }

    public static class Jwt {
        private String secret;
        private Duration accessTtl = Duration.ofHours(8);
        private Duration refreshTtl = Duration.ofDays(14);

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public Duration getAccessTtl() {
            return accessTtl;
        }

        public void setAccessTtl(Duration accessTtl) {
            this.accessTtl = accessTtl;
        }

        public Duration getRefreshTtl() {
            return refreshTtl;
        }

        public void setRefreshTtl(Duration refreshTtl) {
            this.refreshTtl = refreshTtl;
        }
    }

    public static class Crypto {
        private String tokenKey;

        public String getTokenKey() {
            return tokenKey;
        }

        public void setTokenKey(String tokenKey) {
            this.tokenKey = tokenKey;
        }
    }

    public static class Cors {
        private String allowedOrigins = "http://localhost:4200";

        public List<String> origins() {
            return Arrays.stream(allowedOrigins.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .toList();
        }

        public String getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(String allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class Sync {
        private long scheduledIntervalMs = 1_800_000;
        private long minIntervalMs = 120_000;

        public long getScheduledIntervalMs() {
            return scheduledIntervalMs;
        }

        public void setScheduledIntervalMs(long scheduledIntervalMs) {
            this.scheduledIntervalMs = scheduledIntervalMs;
        }

        public long getMinIntervalMs() {
            return minIntervalMs;
        }

        public void setMinIntervalMs(long minIntervalMs) {
            this.minIntervalMs = minIntervalMs;
        }
    }
}
