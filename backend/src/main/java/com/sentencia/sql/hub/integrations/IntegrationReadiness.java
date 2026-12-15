package com.sentencia.sql.hub.integrations;

import com.sentencia.sql.hub.games.Game;

public record IntegrationReadiness(
        boolean configured,
        Game.Status status,
        String reason
) {
    public static IntegrationReadiness active(String reason) {
        return new IntegrationReadiness(true, Game.Status.ACTIVE, reason);
    }

    public static IntegrationReadiness needsCredentials(String reason) {
        return new IntegrationReadiness(false, Game.Status.REQUIRES_CREDENTIALS, reason);
    }

    public static IntegrationReadiness needsApproval(String reason) {
        return new IntegrationReadiness(false, Game.Status.REQUIRES_APPROVAL, reason);
    }

    public static IntegrationReadiness planned(String reason) {
        return new IntegrationReadiness(false, Game.Status.PLANNED, reason);
    }
}
