package com.teammaravilla.api.shoppinglist;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/lists")
public class ShoppingListController {
    private final ShoppingListService lists;

    public ShoppingListController(ShoppingListService lists) { this.lists = lists; }

    @GetMapping
    public List<ShoppingListResponse> findAll(@AuthenticationPrincipal UUID userId) {
        return lists.findAll(userId);
    }

    @GetMapping("/{id}")
    public ShoppingListResponse findById(@AuthenticationPrincipal UUID userId,
            @PathVariable @Pattern(regexp = CreateShoppingListRequest.UUID_PATTERN) String id) {
        return lists.findById(userId, UUID.fromString(id));
    }

    @PostMapping
    public ResponseEntity<ShoppingListResponse> create(@AuthenticationPrincipal UUID userId,
            @Valid @RequestBody CreateShoppingListRequest request) {
        var response = lists.create(userId, request);
        return ResponseEntity.created(URI.create("/api/lists/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    public ShoppingListResponse update(@AuthenticationPrincipal UUID userId,
            @PathVariable @Pattern(regexp = CreateShoppingListRequest.UUID_PATTERN) String id,
            @Valid @RequestBody UpdateShoppingListRequest request) {
        return lists.update(userId, UUID.fromString(id), request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId,
            @PathVariable @Pattern(regexp = CreateShoppingListRequest.UUID_PATTERN) String id) {
        lists.delete(userId, UUID.fromString(id));
        return ResponseEntity.noContent().build();
    }
}
