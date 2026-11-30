package com.teammaravilla.api.shoppinglist;

import java.time.Instant;
import java.time.ZoneOffset;

public record ListItemResponse(String productId, int quantity, boolean checked,
                               int position, Instant addedAt) {
    public static ListItemResponse from(ListItem item) {
        return new ListItemResponse(item.getId().getProductId(), item.getQuantity(), item.isChecked(),
                item.getPosition(), item.getAddedAt().toInstant(ZoneOffset.UTC));
    }
}
