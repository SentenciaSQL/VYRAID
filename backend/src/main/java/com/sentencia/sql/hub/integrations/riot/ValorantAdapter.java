package com.sentencia.sql.hub.integrations.riot;

import com.sentencia.sql.hub.integrations.GameAdapter;
import com.sentencia.sql.hub.integrations.GameCapability;
import com.sentencia.sql.hub.integrations.IntegrationReadiness;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;

@Component
public class ValorantAdapter implements GameAdapter {

    @Override
    public String gameId() {
        return "valorant";
    }

    @Override
    public Set<GameCapability> capabilities() {
        return EnumSet.of(GameCapability.PROFILE, GameCapability.STATISTICS, GameCapability.MATCH_HISTORY, GameCapability.RANKING);
    }

    @Override
    public IntegrationReadiness readiness() {
        return IntegrationReadiness.needsApproval(
                "VALORANT no expone datos de jugador en la API pública de Riot sin una asociación y aprobación específicas. Esta integración queda preparada y no se muestra como activa.");
    }
}
