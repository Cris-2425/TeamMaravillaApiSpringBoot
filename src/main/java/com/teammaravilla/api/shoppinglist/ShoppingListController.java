package com.teammaravilla.api.shoppinglist;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(name = "Listas")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/lists")
public class ShoppingListController {
    private final ShoppingListService lists;

    public ShoppingListController(ShoppingListService lists) { this.lists = lists; }

    @GetMapping
    @Operation(summary = "Listar solo las listas propias")
    @ApiResponse(responseCode = "200", description = "Listas del usuario")
    public List<ShoppingListResponse> findAll(@AuthenticationPrincipal UUID userId) {
        return lists.findAll(userId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar una lista propia")
    @ApiResponse(responseCode = "200", description = "Lista con items")
    @ApiResponse(responseCode = "400", description = "UUID inválido")
    @ApiResponse(responseCode = "404", description = "Lista inexistente o ajena")
    public ShoppingListResponse findById(@AuthenticationPrincipal UUID userId,
            @PathVariable @Pattern(regexp = CreateShoppingListRequest.UUID_PATTERN) String id) {
        return lists.findById(userId, UUID.fromString(id));
    }

    @PostMapping
    @Operation(summary = "Crear lista con UUID proporcionado por el cliente")
    @ApiResponse(responseCode = "201", description = "Lista creada; Location indica su URI")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "404", description = "Identificador no disponible")
    @ApiResponse(responseCode = "409", description = "Ya existe una lista propia con ese UUID")
    public ResponseEntity<ShoppingListResponse> create(@AuthenticationPrincipal UUID userId,
            @Valid @RequestBody CreateShoppingListRequest request) {
        var response = lists.create(userId, request);
        return ResponseEntity.created(URI.create("/api/lists/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modificar nombre y fondo de una lista propia")
    @ApiResponse(responseCode = "200", description = "Lista actualizada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "404", description = "Lista inexistente o ajena")
    public ShoppingListResponse update(@AuthenticationPrincipal UUID userId,
            @PathVariable @Pattern(regexp = CreateShoppingListRequest.UUID_PATTERN) String id,
            @Valid @RequestBody UpdateShoppingListRequest request) {
        return lists.update(userId, UUID.fromString(id), request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar lista propia y sus items; conservar productos")
    @ApiResponse(responseCode = "204", description = "Lista eliminada")
    @ApiResponse(responseCode = "400", description = "UUID inválido")
    @ApiResponse(responseCode = "404", description = "Lista inexistente o ajena")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId,
            @PathVariable @Pattern(regexp = CreateShoppingListRequest.UUID_PATTERN) String id) {
        lists.delete(userId, UUID.fromString(id));
        return ResponseEntity.noContent().build();
    }
}
