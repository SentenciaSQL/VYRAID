package com.sentencia.sql.hub.integrations;

import com.sentencia.sql.hub.connectedaccounts.ConnectedAccount;
import com.sentencia.sql.hub.infrastructure.error.ApiException;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedChallenge;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedEquipment;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedItem;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedMatch;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedProfile;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.NormalizedRanking;
import com.sentencia.sql.hub.integrations.model.NormalizedModels.StatisticSnapshot;

import java.util.List;
import java.util.Set;

public interface GameAdapter {

    String gameId();

    Set<GameCapability> capabilities();

    IntegrationReadiness readiness();

    default boolean supports(GameCapability capability) {
        return capabilities().contains(capability);
    }

    default NormalizedProfile fetchProfile(ConnectedAccount account) {
        throw unsupported(GameCapability.PROFILE);
    }

    default List<StatisticSnapshot> fetchStatistics(ConnectedAccount account) {
        throw unsupported(GameCapability.STATISTICS);
    }

    default List<NormalizedItem> fetchInventory(ConnectedAccount account) {
        throw unsupported(GameCapability.INVENTORY);
    }

    default List<NormalizedEquipment> fetchEquipment(ConnectedAccount account) {
        throw unsupported(GameCapability.EQUIPMENT);
    }

    default List<NormalizedMatch> fetchMatches(ConnectedAccount account, int page, int count) {
        throw unsupported(GameCapability.MATCH_HISTORY);
    }

    default List<NormalizedChallenge> fetchChallenges(ConnectedAccount account) {
        throw unsupported(GameCapability.CHALLENGES);
    }

    default NormalizedRanking fetchRanking(ConnectedAccount account) {
        throw unsupported(GameCapability.RANKING);
    }

    default ApiException unsupported(GameCapability capability) {
        return ApiException.badRequest(
                "CAPABILITY_UNSUPPORTED",
                "La integración " + gameId() + " no proporciona " + capability + "."
        );
    }
}
