package com.nookbook.order.repository;

import com.nookbook.order.model.Order;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @EntityGraph(attributePaths = "orderItems")
    List<Order> findAllByUserIdOrderByOrderDateDesc(Long userId);

    @EntityGraph(attributePaths = "orderItems")
    Optional<Order> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = "orderItems")
    List<Order> findAllByOrderByOrderDateDesc();

    @EntityGraph(attributePaths = "orderItems")
    List<Order> findAllByStatusOrderByOrderDateDesc(Order.Status status);
}
