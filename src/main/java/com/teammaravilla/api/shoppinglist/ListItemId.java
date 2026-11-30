package com.teammaravilla.api.shoppinglist;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class ListItemId implements Serializable {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "list_id", nullable = false, length = 36)
    private UUID listId;

    @Column(name = "product_id", nullable = false, length = 64)
    private String productId;

    protected ListItemId() {
    }

    public ListItemId(UUID listId, String productId) {
        this.listId = Objects.requireNonNull(listId);
        this.productId = Objects.requireNonNull(productId);
    }

    public UUID getListId() { return listId; }
    public String getProductId() { return productId; }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ListItemId that)) return false;
        return Objects.equals(listId, that.listId) && Objects.equals(productId, that.productId);
    }

    @Override
    public int hashCode() { return Objects.hash(listId, productId); }
}
