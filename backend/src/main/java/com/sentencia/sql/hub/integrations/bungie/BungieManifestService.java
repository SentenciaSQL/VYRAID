package com.sentencia.sql.hub.integrations.bungie;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class BungieManifestService {

    private static final Logger log = LoggerFactory.getLogger(BungieManifestService.class);
    private static final String VERSION_KEY = "vyraid:bungie:manifest:version";

    private final BungieClient client;
    private final BungieProperties properties;
    private final StringRedisTemplate redis;
    private final Map<Long, ItemDef> items = new ConcurrentHashMap<>();
    private volatile String loadedVersion;

    public BungieManifestService(BungieClient client, BungieProperties properties, StringRedisTemplate redis) {
        this.client = client;
        this.properties = properties;
        this.redis = redis;
    }

    public ItemDef lookup(long hash) {
        ensureLoaded();
        return items.get(hash);
    }

    public synchronized void ensureLoaded() {
        if (!properties.hasApiKey()) {
            return;
        }
        try {
            JsonNode manifest = client.requireResponse(client.manifest());
            String version = manifest.path("version").asText();
            String cached = redis.opsForValue().get(VERSION_KEY);
            if (version.equals(loadedVersion) && version.equals(cached) && !items.isEmpty()) {
                return;
            }
            JsonNode paths = manifest.path("jsonWorldComponentContentPaths").path("en");
            String itemPath = paths.path("DestinyInventoryItemDefinition").asText(null);
            if (itemPath == null || itemPath.isBlank()) {
                log.warn("DestinyInventoryItemDefinition path missing from manifest");
                return;
            }
            String url = properties.getApiBase() + itemPath;
            log.info("Downloading Destiny 2 item definitions from official manifest {}", version);
            JsonNode definitions = client.downloadJson(url);
            items.clear();
            definitions.fields().forEachRemaining(entry -> {
                JsonNode def = entry.getValue();
                long hash = Integer.toUnsignedLong(def.path("hash").asInt());
                JsonNode display = def.path("displayProperties");
                String name = display.path("name").asText("Unknown");
                String icon = display.path("icon").asText("");
                String type = def.path("itemTypeDisplayName").asText("");
                String tier = def.path("inventory").path("tierTypeName").asText("");
                items.put(hash, new ItemDef(hash, name, icon, type, tier));
            });
            loadedVersion = version;
            redis.opsForValue().set(VERSION_KEY, version, Duration.ofDays(7));
            log.info("Loaded {} Destiny item definitions", items.size());
        } catch (Exception e) {
            log.warn("Could not load Bungie manifest: {}", e.getMessage());
        }
    }

    public record ItemDef(long hash, String name, String icon, String type, String tier) {
    }
}
