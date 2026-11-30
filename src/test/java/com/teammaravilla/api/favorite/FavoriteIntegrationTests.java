package com.teammaravilla.api.favorite;

import com.teammaravilla.api.auth.JwtService;
import com.teammaravilla.api.auth.JwtTestSupport;
import com.teammaravilla.api.user.User;
import com.teammaravilla.api.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FavoriteIntegrationTests extends JwtTestSupport {
    @Autowired MockMvc mvc;
    @Autowired JwtService tokens;
    @Autowired UserRepository users;
    @Autowired FavoriteRepository favorites;
    @Autowired JdbcTemplate jdbc;
    User owner;
    User other;

    @BeforeEach
    void fixtures() { owner = user(); other = user(); }

    @Test
    void allRoutesRequireValidJwt() throws Exception {
        for (String token : List.of("", "Bearer invalid")) {
            for (var request : List.of(get("/api/favorites"), put("/api/favorites/1"), delete("/api/favorites/1"))) {
                mvc.perform(request.header("Authorization", token)).andExpect(status().isUnauthorized());
            }
        }
    }

    @Test
    void putIsIdempotentAndGetReturnsSortedRecipeIds() throws Exception {
        for (int recipeId : List.of(2, 1, 1)) {
            mvc.perform(put("/api/favorites/" + recipeId).header("Authorization", bearer(owner)))
                    .andExpect(status().isNoContent());
        }
        mvc.perform(get("/api/favorites").header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andExpect(content().json("{\"recipeIds\":[1,2]}"));
        assertThat(favorites.findRecipeIds(owner.getId())).containsExactly(1, 2);
    }

    @Test
    void usersAreIsolatedAndClientUserIdCannotChooseOwner() throws Exception {
        mvc.perform(put("/api/favorites/1").param("userId", other.getId().toString())
                        .header("Authorization", bearer(owner))).andExpect(status().isNoContent());
        mvc.perform(put("/api/favorites/2").header("Authorization", bearer(other))).andExpect(status().isNoContent());
        mvc.perform(get("/api/favorites").param("userId", other.getId().toString()).header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andExpect(content().json("{\"recipeIds\":[1]}"));
        mvc.perform(get("/api/favorites").header("Authorization", bearer(other)))
                .andExpect(status().isOk()).andExpect(content().json("{\"recipeIds\":[2]}"));
    }

    @Test
    void deleteIsIdempotentAndCannotDeleteOtherUsersFavorite() throws Exception {
        favorites.insert(owner.getId(), 1);
        favorites.insert(other.getId(), 1);
        for (int i = 0; i < 2; i++) {
            mvc.perform(delete("/api/favorites/1").param("userId", other.getId().toString())
                            .header("Authorization", bearer(owner))).andExpect(status().isNoContent());
        }
        assertThat(favorites.findRecipeIds(owner.getId())).isEmpty();
        assertThat(favorites.findRecipeIds(other.getId())).containsExactly(1);
        assertThat(jdbc.queryForObject("select count(*) from recipes where id = 1", Integer.class)).isEqualTo(1);
    }

    @Test
    void missingRecipeReturns404ForPutAndDelete() throws Exception {
        for (var request : List.of(put("/api/favorites/-1"), delete("/api/favorites/-1"))) {
            mvc.perform(request.header("Authorization", bearer(owner)))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("Receta no encontrada"));
        }
        assertThat(favorites.findRecipeIds(owner.getId())).isEmpty();
    }

    @Test
    void malformedRecipeIdReturns400() throws Exception {
        mvc.perform(put("/api/favorites/not-a-number").header("Authorization", bearer(owner)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void databaseRejectsUnknownUser() {
        assertThatThrownBy(() -> favorites.insert(UUID.randomUUID(), 1)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void databaseRejectsUnknownRecipe() {
        assertThatThrownBy(() -> favorites.insert(owner.getId(), -1)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private String bearer(User user) { return "Bearer " + tokens.create(user.getId()); }

    private User user() {
        String name = "f" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        return users.saveAndFlush(new User(name, name + "@example.com",
                "$2a$10$9N8N35BVs5TLqGL3pspAte5OWWA2a2aZIs.EGp7At7txYakFERMue"));
    }
}
