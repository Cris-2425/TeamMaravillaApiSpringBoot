package com.teammaravilla.api.shoppinglist;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@Tag(name = "Items")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/lists/{listId}/items")
public class ListItemController {
    private final ListItemService items;

    public ListItemController(ListItemService items) { this.items = items; }

    @PutMapping("/{productId}")
    @Operation(summary = "Establecer cantidad y estado; identidad idempotente por lista/producto")
    @ApiResponse(responseCode = "200", description = "Item creado o actualizado")
    @ApiResponse(responseCode = "400", description = "Cantidad entera menor que 1 o datos inválidos")
    @ApiResponse(responseCode = "404", description = "Lista ajena/inexistente o producto inexistente")
    @ApiResponse(responseCode = "409", description = "No quedan posiciones disponibles")
    public ListItemResponse put(@AuthenticationPrincipal UUID userId,
            @PathVariable @Pattern(regexp = CreateShoppingListRequest.UUID_PATTERN) String listId,
            @PathVariable @NotBlank @Size(max = 64) String productId,
            @Valid @RequestBody PutListItemRequest request) {
        return items.put(userId, UUID.fromString(listId), productId, request);
    }

    @DeleteMapping("/{productId}")
    @Operation(summary = "Eliminar item si existe en una lista propia")
    @ApiResponse(responseCode = "204", description = "Item eliminado o ya ausente")
    @ApiResponse(responseCode = "400", description = "Identificadores inválidos")
    @ApiResponse(responseCode = "404", description = "Lista inexistente o ajena")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId,
            @PathVariable @Pattern(regexp = CreateShoppingListRequest.UUID_PATTERN) String listId,
            @PathVariable @NotBlank @Size(max = 64) String productId) {
        items.delete(userId, UUID.fromString(listId), productId);
        return ResponseEntity.noContent().build();
    }
}
