package com.sentencia.sql.hub.users;

import com.sentencia.sql.hub.infrastructure.security.UserPrincipal;
import com.sentencia.sql.hub.users.dto.UserDtos.UpdatePreferencesRequest;
import com.sentencia.sql.hub.users.dto.UserDtos.UpdateProfileRequest;
import com.sentencia.sql.hub.users.dto.UserDtos.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "Perfil del usuario autenticado")
    public UserResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return userService.me(principal.id());
    }

    @PatchMapping("/me")
    @Operation(summary = "Actualizar nombre visible")
    public UserResponse update(@AuthenticationPrincipal UserPrincipal principal,
                               @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(principal.id(), request);
    }

    @PatchMapping("/me/preferences")
    @Operation(summary = "Actualizar preferencias")
    public UserResponse updatePreferences(@AuthenticationPrincipal UserPrincipal principal,
                                          @RequestBody UpdatePreferencesRequest request) {
        return userService.updatePreferences(principal.id(), request);
    }
}
