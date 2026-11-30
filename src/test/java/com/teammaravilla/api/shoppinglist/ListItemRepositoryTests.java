package com.teammaravilla.api.shoppinglist;

import com.teammaravilla.api.product.*;
import com.teammaravilla.api.user.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate", showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ListItemRepositoryTests {
    @Autowired ListItemRepository items;
    @Autowired ShoppingListRepository lists;
    @Autowired ProductRepository products;
    @Autowired UserRepository users;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;

    @Test
    void persistsCompositeIdentityStateAndOrderedItems() {
        ShoppingList list = list();
        Product first = product();
        Product second = product();
        items.saveAndFlush(new ListItem(list, second, 3, true, 1));
        items.saveAndFlush(new ListItem(list, first, 1, false, 0));
        em.clear();
        var loaded = items.findForList(list.getId());
        assertThat(loaded).extracting(i -> i.getId().getProductId()).containsExactly(first.getId(), second.getId());
        assertThat(loaded.get(1).getQuantity()).isEqualTo(3);
        assertThat(loaded.get(1).isChecked()).isTrue();
        assertThat(loaded.get(1).getAddedAt()).isNotNull();
        assertThat(items.findLastPosition(list.getId())).isEqualTo(1);
    }

    @Test
    void duplicateProductCannotOverwriteExistingItem() {
        ShoppingList list = list();
        Product product = product();
        items.saveAndFlush(new ListItem(list, product, 1, false, 0));
        em.clear();
        assertThatThrownBy(() -> items.saveAndFlush(new ListItem(
                em.getReference(ShoppingList.class, list.getId()),
                em.getReference(Product.class, product.getId()), 9, true, 1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void databaseRejectsZeroQuantity() {
        ShoppingList list = list();
        Product product = product();
        assertThatThrownBy(() -> rawInsert(list.getId(), product.getId(), 0, 0, 0))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("ck_list_items_quantity");
    }

    @Test
    void databaseRejectsInvalidCheckedValue() {
        ShoppingList list = list();
        Product product = product();
        assertThatThrownBy(() -> rawInsert(list.getId(), product.getId(), 1, 2, 0))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("ck_list_items_checked");
    }

    @Test
    void databaseRejectsUnknownProduct() {
        ShoppingList list = list();
        assertThatThrownBy(() -> rawInsert(list.getId(), "missing_" + UUID.randomUUID(), 1, 0, 0))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deletingListCascadesOnlyToItems() {
        ShoppingList list = list();
        Product product = product();
        items.saveAndFlush(new ListItem(list, product, 1, false, 0));
        lists.delete(list);
        lists.flush();
        em.clear();
        assertThat(items.findForList(list.getId())).isEmpty();
        assertThat(products.findById(product.getId())).isPresent();
    }

    private ShoppingList list() {
        String name = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        User user = users.saveAndFlush(new User(name, name + "@example.com",
                "$2a$10$9N8N35BVs5TLqGL3pspAte5OWWA2a2aZIs.EGp7At7txYakFERMue"));
        return lists.saveAndFlush(new ShoppingList(UUID.randomUUID(), user, "Lista", ListBackground.FONDO1));
    }

    private Product product() {
        return products.saveAndFlush(new Product("test_" + UUID.randomUUID(), "Producto", ProductCategory.OTHER, null));
    }

    private void rawInsert(UUID listId, String productId, int quantity, int checked, int position) {
        jdbc.update("""
                insert into list_items (list_id, product_id, quantity, checked, position, added_at)
                values (?, ?, ?, ?, ?, UTC_TIMESTAMP(6))
                """, listId.toString(), productId, quantity, checked, position);
    }
}
