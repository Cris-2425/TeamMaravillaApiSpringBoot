package com.teammaravilla.api.shoppinglist;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

public record ShoppingListResponse(UUID id, String name, ListBackground background,
                                   List<ListItemResponse> items, Instant createdAt, Instant updatedAt) {
    public static ShoppingListResponse from(ShoppingList list, List<ListItemResponse> items) {
        return new ShoppingListResponse(list.getId(), list.getName(), list.getBackground(),
                List.copyOf(items), list.getCreatedAt().toInstant(ZoneOffset.UTC),
                list.getUpdatedAt().toInstant(ZoneOffset.UTC));
    }
}
