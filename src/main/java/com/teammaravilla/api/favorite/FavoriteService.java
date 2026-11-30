package com.teammaravilla.api.favorite;

import com.teammaravilla.api.recipe.RecipeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@Service
public class FavoriteService {
    private final FavoriteRepository favorites;
    private final RecipeRepository recipes;

    public FavoriteService(FavoriteRepository favorites, RecipeRepository recipes) {
        this.favorites = favorites;
        this.recipes = recipes;
    }

    @Transactional(readOnly = true)
    public FavoriteResponse findAll(UUID userId) {
        return new FavoriteResponse(favorites.findRecipeIds(userId));
    }

    @Transactional
    public void put(UUID userId, int recipeId) {
        lockAndValidate(userId, recipeId);
        if (!favorites.exists(userId, recipeId)) favorites.insert(userId, recipeId);
    }

    @Transactional
    public void delete(UUID userId, int recipeId) {
        lockAndValidate(userId, recipeId);
        favorites.delete(userId, recipeId);
    }

    private void lockAndValidate(UUID userId, int recipeId) {
        if (!favorites.lockUser(userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticación requerida");
        }
        if (!recipes.existsById(recipeId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Receta no encontrada");
        }
    }
}
