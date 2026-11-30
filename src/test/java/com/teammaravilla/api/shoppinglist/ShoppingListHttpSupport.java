package com.teammaravilla.api.shoppinglist;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.teammaravilla.api.auth.JwtService;
import com.teammaravilla.api.auth.JwtTestSupport;
import com.teammaravilla.api.product.ProductRepository;
import com.teammaravilla.api.user.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class ShoppingListHttpSupport extends JwtTestSupport {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired ShoppingListRepository lists;
    @Autowired ListItemRepository items;
    @Autowired ProductRepository products;
    @Autowired JwtService tokens;
    @Autowired EntityManager em;
    User owner;
    User other;

    @BeforeEach
    void usersForTest() { owner = user(); other = user(); }

    String bearer(User user) { return "Bearer " + tokens.create(user.getId()); }

    ShoppingList list(User user) {
        return lists.saveAndFlush(new ShoppingList(UUID.randomUUID(), user, "Compra", ListBackground.FONDO1));
    }

    void item(ShoppingList list, String productId, int position) {
        items.saveAndFlush(new ListItem(list, products.findById(productId).orElseThrow(), 1, false, position));
    }

    JsonNode body(ResultActions action) throws Exception {
        return json.readTree(action.andReturn().getResponse().getContentAsByteArray());
    }

    private User user() {
        String name = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        return users.saveAndFlush(new User(name, name + "@example.com",
                "$2a$10$9N8N35BVs5TLqGL3pspAte5OWWA2a2aZIs.EGp7At7txYakFERMue"));
    }
}
