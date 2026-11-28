package com.dailycodework.dreamshops.repository;

import com.dailycodework.dreamshops.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Override
    @EntityGraph(attributePaths = "category")
    Page<Product> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "category")
    List<Product> findByCategoryNameIgnoreCase(String category);

    @EntityGraph(attributePaths = "category")
    List<Product> findByBrandIgnoreCase(String brand);

    @EntityGraph(attributePaths = "category")
    List<Product> findByCategoryNameIgnoreCaseAndBrandIgnoreCase(String category, String brand);

    @EntityGraph(attributePaths = "category")
    List<Product> findByNameIgnoreCase(String name);

    @EntityGraph(attributePaths = "category")
    List<Product> findByBrandIgnoreCaseAndNameIgnoreCase(String brand, String name);

    Long countByBrandIgnoreCaseAndNameIgnoreCase(String brand, String name);

    /**
     * Atomically takes stock. Returns 0 when there is not enough inventory, so concurrent
     * checkouts can never oversell (the WHERE clause is evaluated under the row lock).
     */
    @Modifying
    @Query(value = "UPDATE products SET inventory = inventory - :quantity, version = version + 1 "
            + "WHERE id = :productId AND inventory >= :quantity", nativeQuery = true)
    int decrementInventory(@Param("productId") Long productId, @Param("quantity") int quantity);
}
