package com.teammaravilla.api.auth;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Autenticación")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/auth")
public class CurrentUserController {

    private final AuthenticationService authentication;

    public CurrentUserController(AuthenticationService authentication) {
        this.authentication = authentication;
    }

    @GetMapping("/me")
    @Operation(summary = "Consultar el usuario del JWT")
    @ApiResponse(responseCode = "200", description = "Usuario autenticado")
    public ResponseEntity<UserResponse> me(
            @AuthenticationPrincipal UUID userId
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(authentication.currentUser(userId));
    }
}