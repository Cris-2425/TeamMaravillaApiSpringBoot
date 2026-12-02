package com.teammaravilla.api.auth;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

public record RegisterRequest(
        @NotBlank
        @Size(min = 3, max = 30)
        @Pattern(regexp = "[a-z0-9._-]+")
        @Schema(example = "alumno.dam", description = "Se recorta y normaliza a minúsculas") String username,

        @NotBlank
        @Email
        @Size(max = 254)
        @Schema(example = "alumno@example.com") String email,

        @NotBlank
        @Size(min = 12, max = 72)
        @Schema(description = "Máximo 72 bytes UTF-8. No se recorta ni normaliza.",
                accessMode = Schema.AccessMode.WRITE_ONLY, format = "password") String password

) {

    public RegisterRequest {
        username = normalize(username);
        email = normalize(email);
    }

    private static String normalize(String value) {
        return value == null ? null : value.strip().toLowerCase(Locale.ROOT);
    }

    @JsonIgnore
    @AssertTrue(message = "La contraseña no puede superar 72 bytes UTF-8")
    public boolean isPasswordWithinBcryptLimit() {
        return password == null
                || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    public String toString() {
        return "RegisterRequest[REDACTED]";
    }
}