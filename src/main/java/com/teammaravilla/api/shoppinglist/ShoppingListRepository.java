package com.teammaravilla.api.shoppinglist;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ShoppingListRepository extends JpaRepository<ShoppingList, UUID> {
    List<ShoppingList> findAllByUser_IdOrderByCreatedAtDescIdAsc(UUID userId);

    Optional<ShoppingList> findByIdAndUser_Id(UUID id, UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from ShoppingList l where l.id = :id and l.user.id = :userId")
    Optional<ShoppingList> findOwnedForUpdate(@Param("id") UUID id, @Param("userId") UUID userId);
}
