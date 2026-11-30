package com.teammaravilla.api.shoppinglist;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateShoppingListRequest(
        @NotBlank @Size(max = 120) String name,
        @NotNull ListBackground background) {
}
