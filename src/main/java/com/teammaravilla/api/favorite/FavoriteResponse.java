package com.teammaravilla.api.favorite;

import java.util.List;

public record FavoriteResponse(List<Integer> recipeIds) {
    public FavoriteResponse { recipeIds = List.copyOf(recipeIds); }
}
