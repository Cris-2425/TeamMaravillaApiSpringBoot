package com.teammaravilla.api.shoppinglist;

import com.teammaravilla.api.product.Product;
import jakarta.persistence.*;
import org.springframework.data.domain.Persistable;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "list_items")
public class ListItem implements Persistable<ListItemId> {
    @EmbeddedId
    private ListItemId id;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, columnDefinition = "BOOLEAN")
    private boolean checked;

    @Column(nullable = false, updatable = false)
    private int position;

    @Column(name = "added_at", nullable = false, updatable = false)
    private LocalDateTime addedAt;

    @Transient
    private boolean newEntity = true;

    protected ListItem() {
    }

    public ListItem(ShoppingList list, Product product, int quantity, boolean checked, int position) {
        this.id = new ListItemId(list.getId(), product.getId());
        this.quantity = quantity;
        this.checked = checked;
        this.position = position;
    }

    public boolean updateState(int quantity, boolean checked) {
        if (this.quantity == quantity && this.checked == checked) return false;
        this.quantity = quantity;
        this.checked = checked;
        return true;
    }

    @PrePersist
    private void initializeAddedAt() {
        addedAt = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }

    @PostPersist
    @PostLoad
    private void markNotNew() { newEntity = false; }

    @Override
    public ListItemId getId() { return id; }
    @Override
    public boolean isNew() { return newEntity; }
    public int getQuantity() { return quantity; }
    public boolean isChecked() { return checked; }
    public int getPosition() { return position; }
    public LocalDateTime getAddedAt() { return addedAt; }
}
