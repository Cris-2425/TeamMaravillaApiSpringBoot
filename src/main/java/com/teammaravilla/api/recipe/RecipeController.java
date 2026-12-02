package com.teammaravilla.api.recipe;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@Tag(name = "Recetas")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/recipes")
public class RecipeController {
    private final RecipeService recipes;

    public RecipeController(RecipeService recipes) {
        this.recipes = recipes;
    }

    @GetMapping
    @Operation(summary = "Consultar catálogo de recetas")
    @ApiResponse(responseCode = "200", description = "Catálogo de recetas")
    public List<RecipeResponse> findAll() {
        return recipes.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar receta e ingredientes ordenados")
    @ApiResponse(responseCode = "200", description = "Receta")
    @ApiResponse(responseCode = "400", description = "Identificador no entero")
    @ApiResponse(responseCode = "404", description = "Receta inexistente")
    public RecipeResponse findById(@PathVariable Integer id) {
        return recipes.findById(id);
    }
}
