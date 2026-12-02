package com.teammaravilla.api.auth;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Autenticación")
@RestController
@RequestMapping("/api/auth")
public class LoginController {
    private final AuthenticationService authentication;
    private final JwtService tokens;

    public LoginController(AuthenticationService authentication, JwtService tokens) {
        this.authentication = authentication;
        this.tokens = tokens;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión")
    @ApiResponse(responseCode = "200", description = "JWT y datos seguros del usuario")
    @ApiResponse(responseCode = "400", description = "Solicitud inválida")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        UserResponse user = authentication.authenticate(request);
        LoginResponse response = new LoginResponse(tokens.create(user.id()), "Bearer", tokens.expiresIn(), user);
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header(HttpHeaders.PRAGMA, "no-cache").body(response);
    }
}
