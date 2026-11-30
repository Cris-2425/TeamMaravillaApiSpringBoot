package com.teammaravilla.api.shoppinglist;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ListItemRepository extends JpaRepository<ListItem, ListItemId> {
    @Query("select i from ListItem i where i.id.listId = :listId order by i.position, i.id.productId")
    List<ListItem> findForList(@Param("listId") UUID listId);

    @Query("select i from ListItem i where i.id.listId in :listIds order by i.id.listId, i.position, i.id.productId")
    List<ListItem> findForLists(@Param("listIds") Collection<UUID> listIds);

    @Query("select coalesce(max(i.position), -1) from ListItem i where i.id.listId = :listId")
    int findLastPosition(@Param("listId") UUID listId);
}
