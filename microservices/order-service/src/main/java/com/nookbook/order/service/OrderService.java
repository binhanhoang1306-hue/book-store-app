package com.nookbook.order.service;

import com.nookbook.order.dto.AdminStatsDto;
import com.nookbook.order.dto.OrderDto;
import com.nookbook.order.dto.OrderItemDto;
import com.nookbook.order.dto.PlaceOrderRequestDto;
import com.nookbook.order.model.Order;
import com.nookbook.order.model.OrderItem;
import com.nookbook.order.repository.OrderRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {
    private static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("299000");
    private static final BigDecimal STANDARD_SHIPPING_FEE = new BigDecimal("25000");

    private final OrderRepository orderRepository;
    private final RestClient restClient;

    @Value("${cart.service.url}")
    private String cartServiceUrl;

    @Value("${catalog.service.url}")
    private String catalogServiceUrl;

    @Value("${engagement.service.url}")
    private String engagementServiceUrl;

    @Transactional
    @SuppressWarnings("unchecked")
    public OrderDto placeOrder(Long userId, String authHeader, PlaceOrderRequestDto req) {
        Map<String, Object> cart = restClient.get()
                .uri(cartServiceUrl + "/api/cart")
                .header("Authorization", authHeader)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});

        List<Map<String, Object>> items = cart == null
                ? List.of()
                : (List<Map<String, Object>>) cart.get("cartItems");
        if (items == null || items.isEmpty()) {
            throw new IllegalStateException("Shopping cart is empty");
        }

        Order order = new Order();
        order.setUserId(userId);
        order.setOrderDate(LocalDateTime.now());
        order.setShippingAddress(req.shippingAddress());
        order.setReceiverName(req.receiverName());
        order.setPhone(req.phone());
        order.setNote(req.note());
        order.setPaymentMethod("BANK_TRANSFER".equalsIgnoreCase(req.paymentMethod())
                ? Order.PaymentMethod.BANK_TRANSFER
                : Order.PaymentMethod.COD);
        order.setPaymentStatus(Order.PaymentStatus.UNPAID);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map<String, Object> ci : items) {
            Long bookId = ((Number) ci.get("bookId")).longValue();
            String bookTitle = String.valueOf(ci.get("bookTitle"));
            int qty = ((Number) ci.get("quantity")).intValue();
            BigDecimal price = new BigDecimal(String.valueOf(ci.get("price")));

            // Reserve stock in Catalog Service
            restClient.post()
                    .uri(catalogServiceUrl + "/api/books/" + bookId + "/stock/reserve?quantity=" + qty)
                    .retrieve()
                    .toBodilessEntity();

            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setBookId(bookId);
            oi.setBookTitle(bookTitle);
            oi.setQuantity(qty);
            oi.setPrice(price);
            order.getOrderItems().add(oi);

            subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(qty)));
        }

        BigDecimal shippingFee = subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0
                ? BigDecimal.ZERO
                : STANDARD_SHIPPING_FEE;
        order.setShippingFee(shippingFee);
        order.setTotal(subtotal);

        Order saved = orderRepository.save(order);

        // Clear cart in Cart Service
        try {
            restClient.delete()
                    .uri(cartServiceUrl + "/api/cart")
                    .header("Authorization", authHeader)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Failed to clear cart for user {}: {}", userId, e.getMessage());
        }

        // Send notification to Engagement Service
        sendNotification(
                userId,
                "Đặt hàng thành công #NB" + saved.getId(),
                "Đơn hàng của bạn đã được tiếp nhận và đang chờ xử lý.",
                saved.getId());

        return toDto(saved);
    }

    public List<OrderDto> getUserOrders(Long userId) {
        return orderRepository.findAllByUserIdOrderByOrderDateDesc(userId).stream()
                .map(this::toDto)
                .toList();
    }

    public OrderDto getOrderById(Long userId, Long orderId) {
        Order o = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        return toDto(o);
    }

    @Transactional
    public OrderDto cancelOrder(Long userId, Long orderId) {
        Order o = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        if (o.getStatus() != Order.Status.PROCESSING) {
            throw new IllegalStateException("Only PROCESSING orders can be cancelled");
        }
        o.setStatus(Order.Status.CANCELLED);
        Order saved = orderRepository.save(o);

        for (OrderItem item : saved.getOrderItems()) {
            try {
                restClient.post()
                        .uri(catalogServiceUrl + "/api/books/" + item.getBookId()
                                + "/stock/release?quantity=" + item.getQuantity())
                        .retrieve()
                        .toBodilessEntity();
            } catch (Exception e) {
                log.warn("Failed to release stock for book {}: {}", item.getBookId(), e.getMessage());
            }
        }

        sendNotification(
                userId,
                "Đã hủy đơn hàng #NB" + saved.getId(),
                "Đơn hàng #NB" + saved.getId() + " đã được hủy theo yêu cầu của bạn.",
                saved.getId());

        return toDto(saved);
    }

    public List<OrderDto> getAllOrders(Order.Status status) {
        List<Order> orders = status == null
                ? orderRepository.findAllByOrderByOrderDateDesc()
                : orderRepository.findAllByStatusOrderByOrderDateDesc(status);
        return orders.stream().map(this::toDto).toList();
    }

    @Transactional
    public OrderDto updateOrderStatus(Long orderId, Order.Status status) {
        Order o = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        o.setStatus(status);
        Order saved = orderRepository.save(o);

        sendNotification(
                saved.getUserId(),
                "Cập nhật đơn hàng #NB" + saved.getId(),
                "Trạng thái đơn hàng đã chuyển sang: " + status.name(),
                saved.getId());

        return toDto(saved);
    }

    @SuppressWarnings("unchecked")
    public AdminStatsDto getAdminStats() {
        List<Order> all = orderRepository.findAll();
        long processing = all.stream().filter(o -> o.getStatus() == Order.Status.PROCESSING).count();
        long shipped = all.stream().filter(o -> o.getStatus() == Order.Status.SHIPPED).count();
        long delivered = all.stream().filter(o -> o.getStatus() == Order.Status.DELIVERED).count();
        long cancelled = all.stream().filter(o -> o.getStatus() == Order.Status.CANCELLED).count();
        BigDecimal revenue = all.stream()
                .filter(o -> o.getStatus() != Order.Status.CANCELLED)
                .map(Order::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long bookCount = 0;
        try {
            Map<String, Object> page = restClient.get()
                    .uri(catalogServiceUrl + "/api/books?size=1")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (page != null && page.get("totalElements") instanceof Number n) {
                bookCount = n.longValue();
            }
        } catch (Exception e) {
            log.warn("Could not fetch bookCount from Catalog Service: {}", e.getMessage());
        }

        return new AdminStatsDto(
                all.size(), processing, shipped, delivered, cancelled, revenue, bookCount);
    }

    private void sendNotification(Long userId, String title, String body, Long orderId) {
        try {
            restClient.post()
                    .uri(engagementServiceUrl + "/api/notifications/internal")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "userId", userId,
                            "title", title,
                            "body", body,
                            "kind", "ORDER",
                            "orderId", orderId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Failed to notify user {}: {}", userId, e.getMessage());
        }
    }

    private OrderDto toDto(Order o) {
        List<OrderItemDto> items = o.getOrderItems().stream()
                .map(i -> new OrderItemDto(
                        i.getId(), i.getBookId(), i.getBookTitle(), i.getQuantity(), i.getPrice()))
                .toList();
        return new OrderDto(
                o.getId(), o.getUserId(), items, o.getOrderDate(), o.getTotal(),
                o.getStatus().name(), o.getShippingAddress(), o.getReceiverName(),
                o.getPhone(), o.getNote(), o.getPaymentMethod().name(),
                o.getPaymentStatus().name(), o.getShippingFee());
    }
}
