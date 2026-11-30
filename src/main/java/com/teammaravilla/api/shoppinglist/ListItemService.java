package com.teammaravilla.api.shoppinglist;

import com.teammaravilla.api.product.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@Service
public class ListItemService {
    private final ShoppingListRepository lists;
    private final ListItemRepository items;
    private final ProductRepository products;

    public ListItemService(ShoppingListRepository lists, ListItemRepository items, ProductRepository products) {
        this.lists = lists;
        this.items = items;
        this.products = products;
    }

    @Transactional
    public ListItemResponse put(UUID userId, UUID listId, String productId, PutListItemRequest request) {
        var list = lists.findOwnedForUpdate(listId, userId).orElseThrow(ShoppingListService::notFound);
        var product = products.findById(productId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
        var item = items.findById(new ListItemId(listId, productId)).orElse(null);
        if (item == null) {
            int lastPosition = items.findLastPosition(listId);
            if (lastPosition == Integer.MAX_VALUE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pueden añadir más items a la lista");
            }
            item = new ListItem(list, product, request.quantity(), request.checked(), lastPosition + 1);
            items.save(item);
            list.touch();
        } else if (item.updateState(request.quantity(), request.checked())) {
            list.touch();
        }
        items.flush();
        return ListItemResponse.from(item);
    }

    @Transactional
    public void delete(UUID userId, UUID listId, String productId) {
        var list = lists.findOwnedForUpdate(listId, userId).orElseThrow(ShoppingListService::notFound);
        var item = items.findById(new ListItemId(listId, productId)).orElse(null);
        if (item != null) {
            items.delete(item);
            list.touch();
            items.flush();
        }
    }
}
