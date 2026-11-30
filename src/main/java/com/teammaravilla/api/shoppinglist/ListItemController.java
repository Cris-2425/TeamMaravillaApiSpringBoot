package com.teammaravilla.api.shoppinglist;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/lists/{listId}/items")
public class ListItemController {
    private final ListItemService items;

    public ListItemController(ListItemService items) { this.items = items; }

    @PutMapping("/{productId}")
    public ListItemResponse put(@AuthenticationPrincipal UUID userId,
            @PathVariable @Pattern(regexp = CreateShoppingListRequest.UUID_PATTERN) String listId,
            @PathVariable @NotBlank @Size(max = 64) String productId,
            @Valid @RequestBody PutListItemRequest request) {
        return items.put(userId, UUID.fromString(listId), productId, request);
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId,
            @PathVariable @Pattern(regexp = CreateShoppingListRequest.UUID_PATTERN) String listId,
            @PathVariable @NotBlank @Size(max = 64) String productId) {
        items.delete(userId, UUID.fromString(listId), productId);
        return ResponseEntity.noContent().build();
    }
}
