package com.sentencia.sql.hub.integrations;

import com.sentencia.sql.hub.integrations.bungie.BungieOAuthService;
import com.sentencia.sql.hub.integrations.steam.SteamLinkService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/integrations")
@Hidden
public class IntegrationCallbackController {

    private final BungieOAuthService bungie;
    private final SteamLinkService steam;

    public IntegrationCallbackController(BungieOAuthService bungie, SteamLinkService steam) {
        this.bungie = bungie;
        this.steam = steam;
    }

    @GetMapping("/bungie/callback")
    public ResponseEntity<Void> bungieCallback(@RequestParam String code, @RequestParam String state) {
        String redirect = bungie.handleCallback(code, state);
        return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, redirect).build();
    }

    @GetMapping("/steam/callback")
    public ResponseEntity<Void> steamCallback(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Enumeration<String> names = request.getParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            params.put(name, request.getParameter(name));
        }
        String redirect = steam.handleCallback(params);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(redirect)).build();
    }
}
