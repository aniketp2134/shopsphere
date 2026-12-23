package com.shopsphere.repository;

import com.shopsphere.entity.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    Optional<Inventory> findByProductId(Long productId);

    @Modifying
    @Query("UPDATE Inventory i SET i.stockQuantity = i.stockQuantity - :qty WHERE i.product.id = :productId AND i.stockQuantity >= :qty")
    int decrementStockAtomically(@Param("productId") Long productId, @Param("qty") int qty);

    @Modifying
    @Query("UPDATE Inventory i SET i.stockQuantity = i.stockQuantity + :qty WHERE i.product.id = :productId")
    int incrementStockAtomically(@Param("productId") Long productId, @Param("qty") int qty);

    @Query("SELECT i FROM Inventory i WHERE i.stockQuantity <= i.lowStockThreshold")
    List<Inventory> findLowStockItems();
}
