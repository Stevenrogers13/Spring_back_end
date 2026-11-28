package com.dailycodework.dreamshops.repository;

import com.dailycodework.dreamshops.model.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = "orderItems")
    Optional<Order> findWithItemsById(Long id);

    @EntityGraph(attributePaths = "orderItems")
    List<Order> findByUserIdOrderByOrderDateDesc(Long userId);

    boolean existsByIdAndUserId(Long id, Long userId);
}
