package com.sentencia.sql.hub.integrations.bungie;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "vyraid.bungie")
public class BungieProperties {

    private String apiKey = "";
    private String clientId = "";
    private String clientSecret = "";
    private String redirectUri = "";
    private String apiBase = "https://www.bungie.net";
    private String platformBase = "https://www.bungie.net/Platform";

    public boolean isConfigured() {
        return notBlank(apiKey) && notBlank(clientId) && notBlank(clientSecret);
    }

    public boolean hasApiKey() {
        return notBlank(apiKey);
    }

    private boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    public String getRedirectUri() {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri) {
        this.redirectUri = redirectUri;
    }

    public String getApiBase() {
        return apiBase;
    }

    public void setApiBase(String apiBase) {
        this.apiBase = apiBase;
    }

    public String getPlatformBase() {
        return platformBase;
    }

    public void setPlatformBase(String platformBase) {
        this.platformBase = platformBase;
    }
}
