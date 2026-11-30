package com.teammaravilla.api.shoppinglist;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ShoppingListIntegrationTests extends ShoppingListHttpSupport {
    @Autowired ShoppingListService service;

    @Test
    void allListAndItemRoutesRequireValidJwt() throws Exception {
        String path = "/api/lists/" + UUID.randomUUID();
        for (String token : List.of("", "Bearer invalid")) {
            var requests = List.of(get("/api/lists"), get(path), post("/api/lists"), put(path), delete(path),
                    put(path + "/items/leche"), delete(path + "/items/leche"));
            for (var request : requests) {
                mvc.perform(request.header("Authorization", token).contentType(APPLICATION_JSON).content("{}"))
                        .andExpect(status().isUnauthorized());
            }
        }
    }

    @Test
    void createKeepsClientUuidAndIgnoresClientOwner() throws Exception {
        UUID id = UUID.randomUUID();
        var request = Map.of("id", id.toString().toUpperCase(Locale.ROOT), "name", "  Semanal  ",
                "background", "FONDO2", "userId", other.getId().toString());
        var result = mvc.perform(post("/api/lists").param("userId", other.getId().toString())
                .header("Authorization", bearer(owner)).contentType(APPLICATION_JSON)
                .content(json.writeValueAsBytes(request)))
                .andExpect(status().isCreated()).andExpect(header().string("Location", "/api/lists/" + id));
        var response = body(result);
        assertThat(response.get("id").asText()).isEqualTo(id.toString());
        assertThat(response.get("name").asText()).isEqualTo("Semanal");
        assertThat(response.get("items").size()).isZero();
        assertThat(response.size()).isEqualTo(6);
        assertThat(response.has("user")).isFalse();
        assertThat(response.has("userId")).isFalse();
        assertThat(lists.findByIdAndUser_Id(id, owner.getId())).isPresent();
        assertThat(lists.findByIdAndUser_Id(id, other.getId())).isEmpty();
    }

    @Test
    void getAllAndDetailContainOnlyOwnData() throws Exception {
        var own = list(owner);
        var foreign = list(other);
        item(own, "leche", 0);
        var response = body(mvc.perform(get("/api/lists").header("Authorization", bearer(owner)))
                .andExpect(status().isOk()));
        assertThat(response.size()).isEqualTo(1);
        assertThat(response.get(0).get("id").asText()).isEqualTo(own.getId().toString());
        assertThat(response.toString()).doesNotContain(foreign.getId().toString(), "password", "hibernate");
        mvc.perform(get("/api/lists/" + own.getId()).header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].productId").value("leche"));
        var others = body(mvc.perform(get("/api/lists").header("Authorization", bearer(other)))
                .andExpect(status().isOk()));
        assertThat(others.size()).isEqualTo(1);
        assertThat(others.get(0).get("id").asText()).isEqualTo(foreign.getId().toString());
    }

    @Test
    void foreignAndMissingListHaveSame404Detail() throws Exception {
        var foreign = list(other);
        for (UUID id : List.of(foreign.getId(), UUID.randomUUID())) {
            mvc.perform(get("/api/lists/" + id).param("userId", other.getId().toString())
                            .header("Authorization", bearer(owner)))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("Lista no encontrada"));
        }
    }

    @Test
    void updateOwnHeaderPreservesItemsAndOwner() throws Exception {
        var own = list(owner);
        item(own, "leche", 0);
        mvc.perform(put("/api/lists/" + own.getId()).header("Authorization", bearer(owner))
                        .contentType(APPLICATION_JSON).content(json.writeValueAsBytes(Map.of(
                                "name", "Nueva", "background", "FONDO4", "userId", other.getId().toString()))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Nueva"))
                .andExpect(jsonPath("$.background").value("FONDO4"))
                .andExpect(jsonPath("$.items[0].productId").value("leche"));
        assertThat(lists.findByIdAndUser_Id(own.getId(), owner.getId())).isPresent();
    }

    @Test
    void updateForeignListReturns404AndDoesNotModifyIt() throws Exception {
        var foreign = list(other);
        mvc.perform(put("/api/lists/" + foreign.getId()).header("Authorization", bearer(owner))
                        .contentType(APPLICATION_JSON).content("{\"name\":\"Ataque\",\"background\":\"FONDO2\"}"))
                .andExpect(status().isNotFound());
        em.clear();
        assertThat(lists.findByIdAndUser_Id(foreign.getId(), other.getId()).orElseThrow().getName()).isEqualTo("Compra");
    }

    @Test
    void deleteOwnListRemovesItemsButNotCatalogOrUser() throws Exception {
        var own = list(owner);
        item(own, "leche", 0);
        mvc.perform(delete("/api/lists/" + own.getId()).header("Authorization", bearer(owner)))
                .andExpect(status().isNoContent());
        em.clear();
        assertThat(items.findForList(own.getId())).isEmpty();
        assertThat(lists.findByIdAndUser_Id(own.getId(), owner.getId())).isEmpty();
        assertThat(products.findById("leche")).isPresent();
        assertThat(users.findById(owner.getId())).isPresent();
    }

    @Test
    void deleteForeignListReturns404AndPreservesIt() throws Exception {
        var foreign = list(other);
        mvc.perform(delete("/api/lists/" + foreign.getId()).header("Authorization", bearer(owner)))
                .andExpect(status().isNotFound());
        assertThat(lists.findByIdAndUser_Id(foreign.getId(), other.getId())).isPresent();
    }

    @Test
    void invalidNameBackgroundAndUuidAre400() throws Exception {
        for (String name : List.of("", "   ", "x".repeat(121))) {
            mvc.perform(post("/api/lists").header("Authorization", bearer(owner)).contentType(APPLICATION_JSON)
                            .content(json.writeValueAsBytes(Map.of("id", UUID.randomUUID().toString(),
                                    "name", name, "background", "FONDO1"))))
                    .andExpect(status().isBadRequest());
        }
        for (String id : List.of("invalid", "1-1-1-1-1", UUID.randomUUID() + "x")) {
            mvc.perform(post("/api/lists").header("Authorization", bearer(owner)).contentType(APPLICATION_JSON)
                            .content(json.writeValueAsBytes(Map.of("id", id, "name", "Lista", "background", "FONDO1"))))
                    .andExpect(status().isBadRequest());
            mvc.perform(get("/api/lists/" + id).header("Authorization", bearer(owner)))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/lists").header("Authorization", bearer(owner)).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("id", UUID.randomUUID().toString(),
                                "name", "Lista", "background", "FONDO5"))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/lists").header("Authorization", bearer(owner)).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateUuidCannotOverwriteAnyList() throws Exception {
        var own = list(owner);
        var foreign = list(other);
        for (var target : List.of(own, foreign)) {
            mvc.perform(post("/api/lists").header("Authorization", bearer(owner)).contentType(APPLICATION_JSON)
                            .content(json.writeValueAsBytes(Map.of("id", target.getId(), "name", "Cambio", "background", "FONDO2"))))
                    .andExpect(status().is(target == own ? 409 : 404));
        }
        em.clear();
        assertThat(lists.findByIdAndUser_Id(foreign.getId(), other.getId()).orElseThrow().getName()).isEqualTo("Compra");
    }

    @Test
    void listingUsesTwoQueriesForHeadersAndItems() {
        var first = list(owner);
        var second = list(owner);
        item(first, "leche", 0);
        item(second, "pan", 0);
        em.flush();
        em.clear();
        var stats = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        boolean enabled = stats.isStatisticsEnabled();
        stats.setStatisticsEnabled(true);
        stats.clear();
        try {
            var response = service.findAll(owner.getId());
            assertThat(response).hasSize(2);
            assertThat(response).allSatisfy(list -> assertThat(list.items()).hasSize(1));
            assertThat(stats.getPrepareStatementCount()).isEqualTo(2);
        } finally { stats.setStatisticsEnabled(enabled); }
    }
}
