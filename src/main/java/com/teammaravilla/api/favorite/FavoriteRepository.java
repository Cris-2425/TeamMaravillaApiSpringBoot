package com.teammaravilla.api.favorite;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public class FavoriteRepository {
    private final JdbcTemplate jdbc;

    public FavoriteRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Integer> findRecipeIds(UUID userId) {
        return jdbc.queryForList("select recipe_id from user_favorite_recipes where user_id = ? order by recipe_id",
                Integer.class, userId.toString());
    }

    // El bloqueo vive hasta el commit del servicio y serializa cambios del mismo usuario.
    public boolean lockUser(UUID userId) {
        return !jdbc.queryForList("select id from users where id = ? for update",
                String.class, userId.toString()).isEmpty();
    }

    public boolean exists(UUID userId, int recipeId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "select exists(select 1 from user_favorite_recipes where user_id = ? and recipe_id = ?)",
                Boolean.class, userId.toString(), recipeId));
    }

    public void insert(UUID userId, int recipeId) {
        jdbc.update("insert into user_favorite_recipes (user_id, recipe_id) values (?, ?)",
                userId.toString(), recipeId);
    }

    public void delete(UUID userId, int recipeId) {
        jdbc.update("delete from user_favorite_recipes where user_id = ? and recipe_id = ?",
                userId.toString(), recipeId);
    }
}
