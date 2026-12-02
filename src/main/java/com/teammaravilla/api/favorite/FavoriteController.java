package com.teammaravilla.api.favorite;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@Tag(name = "Favoritos")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {
    private final FavoriteService favorites;

    public FavoriteController(FavoriteService favorites) { this.favorites = favorites; }

    @GetMapping
    @Operation(summary = "Consultar IDs de recetas favoritas del usuario")
    @ApiResponse(responseCode = "200", description = "IDs de recetas favoritas")
    public FavoriteResponse findAll(@AuthenticationPrincipal UUID userId) {
        return favorites.findAll(userId);
    }

    @PutMapping("/{recipeId}")
    @Operation(summary = "Añadir favorito de forma idempotente")
    @ApiResponse(responseCode = "204", description = "Favorito añadido o ya existente")
    @ApiResponse(responseCode = "400", description = "Identificador no entero")
    @ApiResponse(responseCode = "404", description = "Receta inexistente")
    public ResponseEntity<Void> put(@AuthenticationPrincipal UUID userId, @PathVariable Integer recipeId) {
        favorites.put(userId, recipeId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{recipeId}")
    @Operation(summary = "Eliminar favorito de forma idempotente")
    @ApiResponse(responseCode = "204", description = "Favorito eliminado o ya ausente")
    @ApiResponse(responseCode = "400", description = "Identificador no entero")
    @ApiResponse(responseCode = "404", description = "Receta inexistente")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId, @PathVariable Integer recipeId) {
        favorites.delete(userId, recipeId);
        return ResponseEntity.noContent().build();
    }
}
