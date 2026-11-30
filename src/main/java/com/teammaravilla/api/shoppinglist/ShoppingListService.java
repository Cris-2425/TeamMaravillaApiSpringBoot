package com.teammaravilla.api.shoppinglist;

import com.teammaravilla.api.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ShoppingListService {
    private final ShoppingListRepository lists;
    private final ListItemRepository items;
    private final UserRepository users;

    public ShoppingListService(ShoppingListRepository lists, ListItemRepository items, UserRepository users) {
        this.lists = lists;
        this.items = items;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<ShoppingListResponse> findAll(UUID userId) {
        var ownLists = lists.findAllByUser_IdOrderByCreatedAtDescIdAsc(userId);
        if (ownLists.isEmpty()) return List.of();
        Map<UUID, List<ListItemResponse>> grouped = items.findForLists(
                        ownLists.stream().map(ShoppingList::getId).toList()).stream()
                .collect(Collectors.groupingBy(item -> item.getId().getListId(),
                        Collectors.mapping(ListItemResponse::from, Collectors.toList())));
        return ownLists.stream().map(list -> ShoppingListResponse.from(list,
                grouped.getOrDefault(list.getId(), List.of()))).toList();
    }

    @Transactional(readOnly = true)
    public ShoppingListResponse findById(UUID userId, UUID id) {
        var list = lists.findByIdAndUser_Id(id, userId).orElseThrow(ShoppingListService::notFound);
        return response(list);
    }

    @Transactional
    public ShoppingListResponse create(UUID userId, CreateShoppingListRequest request) {
        UUID id = UUID.fromString(request.id());
        if (lists.findByIdAndUser_Id(id, userId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La lista ya existe");
        }
        if (lists.existsById(id)) throw notFound();
        var user = users.findById(userId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticación requerida"));
        var list = new ShoppingList(id, user, request.name().strip(), request.background());
        try {
            lists.saveAndFlush(list);
        } catch (DataIntegrityViolationException error) {
            // Una inserción concurrente con ese UUID no debe revelar a su propietario.
            if (error.getMostSpecificCause() instanceof SQLException sql && sql.getErrorCode() == 1062) {
                throw notFound();
            }
            throw error;
        }
        return ShoppingListResponse.from(list, List.of());
    }

    @Transactional
    public ShoppingListResponse update(UUID userId, UUID id, UpdateShoppingListRequest request) {
        var list = lists.findOwnedForUpdate(id, userId).orElseThrow(ShoppingListService::notFound);
        list.updateDetails(request.name().strip(), request.background());
        lists.flush();
        return response(list);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        var list = lists.findOwnedForUpdate(id, userId).orElseThrow(ShoppingListService::notFound);
        lists.delete(list);
        lists.flush();
    }

    private ShoppingListResponse response(ShoppingList list) {
        return ShoppingListResponse.from(list,
                items.findForList(list.getId()).stream().map(ListItemResponse::from).toList());
    }

    static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Lista no encontrada");
    }
}
