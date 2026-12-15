package com.sentencia.sql.hub.integrations.cod;

import com.sentencia.sql.hub.integrations.GameAdapter;
import com.sentencia.sql.hub.integrations.GameCapability;
import com.sentencia.sql.hub.integrations.IntegrationReadiness;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class CallOfDutyAdapter implements GameAdapter {

    @Override
    public String gameId() {
        return "call-of-duty";
    }

    @Override
    public Set<GameCapability> capabilities() {
        return Set.of();
    }

    @Override
    public IntegrationReadiness readiness() {
        return IntegrationReadiness.planned(
                "Call of Duty no tiene una API oficial estable para terceros. VYRAID no usa scraping ni servicios no autorizados. La ficha queda lista para una integración futura.");
    }
}
