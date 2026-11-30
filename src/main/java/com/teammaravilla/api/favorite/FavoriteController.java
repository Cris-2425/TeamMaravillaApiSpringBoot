package com.teammaravilla.api.favorite;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {
    private final FavoriteService favorites;

    public FavoriteController(FavoriteService favorites) { this.favorites = favorites; }

    @GetMapping
    public FavoriteResponse findAll(@AuthenticationPrincipal UUID userId) {
        return favorites.findAll(userId);
    }

    @PutMapping("/{recipeId}")
    public ResponseEntity<Void> put(@AuthenticationPrincipal UUID userId, @PathVariable Integer recipeId) {
        favorites.put(userId, recipeId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{recipeId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId, @PathVariable Integer recipeId) {
        favorites.delete(userId, recipeId);
        return ResponseEntity.noContent().build();
    }
}
