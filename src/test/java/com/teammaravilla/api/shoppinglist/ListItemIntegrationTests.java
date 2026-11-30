package com.teammaravilla.api.shoppinglist;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ListItemIntegrationTests extends ShoppingListHttpSupport {
    @Autowired JdbcTemplate jdbc;

    @Test
    void putAddsExistingProductWithPublicFieldsOnly() throws Exception {
        var own = list(owner);
        var response = body(mvc.perform(put(path(own, "leche")).header("Authorization", bearer(owner))
                        .contentType(APPLICATION_JSON).content("{\"quantity\":2,\"checked\":true}"))
                .andExpect(status().isOk()));
        assertThat(response.size()).isEqualTo(5);
        assertThat(response.get("productId").asText()).isEqualTo("leche");
        assertThat(response.get("quantity").asInt()).isEqualTo(2);
        assertThat(response.get("checked").asBoolean()).isTrue();
        assertThat(response.get("position").asInt()).isZero();
        assertThat(response.get("addedAt").asText()).endsWith("Z");
        assertThat(response.has("product")).isFalse();
    }

    @Test
    void identicalPutKeepsIdentityPositionAddedAtAndUpdatedAt() throws Exception {
        var own = list(owner);
        var first = body(mvc.perform(put(path(own, "leche")).header("Authorization", bearer(owner))
                .contentType(APPLICATION_JSON).content("{\"quantity\":2,\"checked\":false}"))
                .andExpect(status().isOk()));
        var previousUpdate = lists.findByIdAndUser_Id(own.getId(), owner.getId()).orElseThrow().getUpdatedAt();
        var second = body(mvc.perform(put(path(own, "leche")).header("Authorization", bearer(owner))
                .contentType(APPLICATION_JSON).content("{\"quantity\":2,\"checked\":false}"))
                .andExpect(status().isOk()));
        assertThat(second).isEqualTo(first);
        assertThat(items.findForList(own.getId())).hasSize(1);
        assertThat(lists.findByIdAndUser_Id(own.getId(), owner.getId()).orElseThrow().getUpdatedAt()).isEqualTo(previousUpdate);
    }

    @Test
    void changingQuantityAndCheckedUpdatesListTimestampAndKeepsItemMetadata() throws Exception {
        var own = list(owner);
        item(own, "leche", 0);
        var oldAdded = items.findForList(own.getId()).getFirst().getAddedAt();
        resetTimestamp(own);
        mvc.perform(put(path(own, "leche")).header("Authorization", bearer(owner))
                        .contentType(APPLICATION_JSON).content("{\"quantity\":5,\"checked\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.quantity").value(5))
                .andExpect(jsonPath("$.checked").value(true));
        em.clear();
        var loaded = items.findForList(own.getId()).getFirst();
        assertThat(loaded.getAddedAt()).isEqualTo(oldAdded);
        assertThat(loaded.getPosition()).isZero();
        assertThat(lists.findByIdAndUser_Id(own.getId(), owner.getId()).orElseThrow().getUpdatedAt().getYear()).isGreaterThan(2000);
    }

    @Test
    void unknownProductReturns404WithoutCreatingItem() throws Exception {
        var own = list(owner);
        mvc.perform(put(path(own, "missing_" + UUID.randomUUID())).header("Authorization", bearer(owner))
                        .contentType(APPLICATION_JSON).content("{\"quantity\":1,\"checked\":false}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("Producto no encontrado"));
        assertThat(items.findForList(own.getId())).isEmpty();
    }

    @Test
    void foreignListRejectsPutAndDeleteEvenWithSpoofedUserId() throws Exception {
        var foreign = list(other);
        item(foreign, "leche", 0);
        mvc.perform(put(path(foreign, "leche")).param("userId", other.getId().toString())
                        .header("Authorization", bearer(owner)).contentType(APPLICATION_JSON)
                        .content("{\"quantity\":9,\"checked\":true}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("Lista no encontrada"));
        mvc.perform(delete(path(foreign, "leche")).header("Authorization", bearer(owner)))
                .andExpect(status().isNotFound());
        mvc.perform(put(path(foreign, "missing")).header("Authorization", bearer(owner))
                        .contentType(APPLICATION_JSON).content("{\"quantity\":1,\"checked\":false}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("Lista no encontrada"));
        assertThat(items.findForList(foreign.getId()).getFirst().getQuantity()).isEqualTo(1);
    }

    @Test
    void deleteItemIsIdempotentAndUpdatesListOnlyWhenChanged() throws Exception {
        var own = list(owner);
        item(own, "leche", 0);
        resetTimestamp(own);
        mvc.perform(delete(path(own, "leche")).header("Authorization", bearer(owner))).andExpect(status().isNoContent());
        var changed = lists.findByIdAndUser_Id(own.getId(), owner.getId()).orElseThrow().getUpdatedAt();
        assertThat(changed.getYear()).isGreaterThan(2000);
        mvc.perform(delete(path(own, "leche")).header("Authorization", bearer(owner))).andExpect(status().isNoContent());
        assertThat(items.findForList(own.getId())).isEmpty();
        assertThat(products.findById("leche")).isPresent();
        assertThat(lists.findByIdAndUser_Id(own.getId(), owner.getId()).orElseThrow().getUpdatedAt()).isEqualTo(changed);
    }

    @Test
    void invalidQuantityOrMissingStateReturns400() throws Exception {
        var own = list(owner);
        for (String quantity : List.of("0", "-1", "1.5", "2147483648", "\"2\"", "null")) {
            mvc.perform(put(path(own, "leche")).header("Authorization", bearer(owner)).contentType(APPLICATION_JSON)
                            .content("{\"quantity\":" + quantity + ",\"checked\":false}"))
                    .andExpect(status().isBadRequest());
        }
        for (String invalid : List.of("{}", "{\"quantity\":1}", "{\"checked\":false}")) {
            mvc.perform(put(path(own, "leche")).header("Authorization", bearer(owner)).contentType(APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest());
        }
        assertThat(items.findForList(own.getId())).isEmpty();
    }

    @Test
    void responsePreservesInsertionOrderAfterDeletionAndAppend() throws Exception {
        var own = list(owner);
        for (String id : List.of("leche", "pan")) {
            mvc.perform(put(path(own, id)).header("Authorization", bearer(owner)).contentType(APPLICATION_JSON)
                    .content("{\"quantity\":1,\"checked\":false}")).andExpect(status().isOk());
        }
        mvc.perform(delete(path(own, "leche")).header("Authorization", bearer(owner))).andExpect(status().isNoContent());
        mvc.perform(put(path(own, "arroz")).header("Authorization", bearer(owner)).contentType(APPLICATION_JSON)
                .content("{\"quantity\":1,\"checked\":false}")).andExpect(status().isOk());
        mvc.perform(get("/api/lists/" + own.getId()).header("Authorization", bearer(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].productId").value("pan"))
                .andExpect(jsonPath("$.items[0].position").value(1))
                .andExpect(jsonPath("$.items[1].productId").value("arroz"))
                .andExpect(jsonPath("$.items[1].position").value(2));
    }

    private String path(ShoppingList list, String productId) { return "/api/lists/" + list.getId() + "/items/" + productId; }

    private void resetTimestamp(ShoppingList list) {
        jdbc.update("update shopping_lists set updated_at = '2000-01-01 00:00:00' where id = ?", list.getId().toString());
        em.clear();
    }
}
