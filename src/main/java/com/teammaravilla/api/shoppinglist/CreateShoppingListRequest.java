package com.teammaravilla.api.shoppinglist;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateShoppingListRequest(
        @NotBlank @Pattern(regexp = UUID_PATTERN) String id,
        @NotBlank @Size(max = 120) String name,
        @NotNull ListBackground background) {
    public static final String UUID_PATTERN =
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";
}
