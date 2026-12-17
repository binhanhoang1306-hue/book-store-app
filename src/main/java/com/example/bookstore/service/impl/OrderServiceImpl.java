package com.example.bookstore.service.impl;

import com.example.bookstore.dto.admin.AdminStatsDto;
import com.example.bookstore.dto.admin.DailyRevenueDto;
import com.example.bookstore.dto.admin.TopBookDto;
import com.example.bookstore.dto.common.PageDto;
import com.example.bookstore.dto.order.OrderDto;
import com.example.bookstore.dto.order.OrderRequestDto;
import com.example.bookstore.dto.order.OrderUpdateRequestDto;
import com.example.bookstore.dto.orderitem.OrderItemDto;
import com.example.bookstore.exception.EntityNotFoundException;
import com.example.bookstore.mapper.OrderItemMapper;
import com.example.bookstore.mapper.OrderMapper;
import com.example.bookstore.model.Book;
import com.example.bookstore.model.CartItem;
import com.example.bookstore.model.Order;
import com.example.bookstore.model.OrderItem;
import com.example.bookstore.model.ShoppingCart;
import com.example.bookstore.model.User;
import com.example.bookstore.repository.book.BookRepository;
import com.example.bookstore.repository.order.OrderRepository;
import com.example.bookstore.repository.orderitem.OrderItemRepository;
import com.example.bookstore.repository.shoppingcart.ShoppingCartRepository;
import com.example.bookstore.repository.user.UserRepository;
import com.example.bookstore.service.OrderService;
import com.example.bookstore.service.ShoppingCartService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    private final OrderMapper orderMapper;
    private final OrderRepository orderRepository;
    private final OrderItemMapper orderItemMapper;
    private final OrderItemRepository orderItemRepository;
    private final ShoppingCartRepository shoppingCartRepository;
    private final ShoppingCartService shoppingCartService;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    @Override
    public OrderDto createOrder(User user, OrderRequestDto requestDto) {
        ShoppingCart shoppingCart = shoppingCartRepository.findById(user.getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        String.format("Can't find shopping cart for user: %s", user.getEmail())
                ));

        if (shoppingCart.getCartItems().isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng của bạn đang trống");
        }

        for (CartItem item : shoppingCart.getCartItems()) {
            int rowsAffected = bookRepository.updateStock(item.getBook().getId(), 
                    item.getQuantity());
            if (rowsAffected == 0) {
                throw new IllegalArgumentException(
                        "Sách '" + item.getBook().getTitle() 
                                + "' không đủ số lượng tồn kho hoặc đã có thay đổi."
                );
            }
        }

        Order order = orderMapper.initOrder(shoppingCart, requestDto);
        order.setUser(user);
        Order savedOrder = orderRepository.save(order);
        shoppingCartService.clearShoppingCart(user.getId());

        eventPublisher.publishEvent(new OrderCreatedEvent(savedOrder));

        return orderMapper.toDto(savedOrder);
    }

    @Override
    public PageDto<OrderDto> getOrderHistory(Long userId, Pageable pageable) {
        Page<Order> orderPage = orderRepository.findOrderByUserId(userId, pageable);
        List<OrderDto> dtos = orderPage.getContent().stream()
                .map(orderMapper::toDto)
                .toList();
        return new PageDto<>(
                dtos,
                orderPage.getNumber(),
                orderPage.getSize(),
                orderPage.getTotalElements(),
                orderPage.getTotalPages()
        );
    }

    @Transactional
    @Override
    public OrderDto updateOrder(Long id, OrderUpdateRequestDto requestDto) {
        Order order = orderRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Unable to update order by id: " + id)
        );
        Order.Status oldStatus = order.getStatus();
        if (requestDto.status() != null && !requestDto.status().isBlank()) {
            Order.Status targetStatus = Order.Status.valueOf(requestDto.status().toUpperCase());
            if (order.getStatus() == Order.Status.DELIVERED
                    && targetStatus != Order.Status.DELIVERED) {
                throw new IllegalStateException("Đơn hàng đã giao thành công, không thể đổi");
            }
            if (order.getStatus() == Order.Status.CANCELLED
                    && targetStatus != Order.Status.CANCELLED) {
                throw new IllegalStateException("Đơn hàng đã hủy, không thể đổi trạng thái");
            }
            if (targetStatus == Order.Status.CANCELLED
                    && order.getStatus() != Order.Status.CANCELLED) {
                for (OrderItem item : order.getOrderItems()) {
                    Book book = item.getBook();
                    book.setStock(book.getStock() + item.getQuantity());
                    bookRepository.save(book);
                }
            }
            order.setStatus(targetStatus);
        }
        if (requestDto.paymentStatus() != null && !requestDto.paymentStatus().isBlank()) {
            order.setPaymentStatus(
                    Order.PaymentStatus.valueOf(requestDto.paymentStatus().toUpperCase())
            );
        }
        Order savedOrder = orderRepository.save(order);

        if (savedOrder.getStatus() != oldStatus) {
            eventPublisher.publishEvent(new OrderStatusChangedEvent(savedOrder));
        }

        return orderMapper.toDto(savedOrder);
    }

    @Transactional
    @Override
    public OrderDto cancelOrder(User user, Long orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow(
                () -> new EntityNotFoundException("Không tìm thấy đơn hàng #" + orderId)
        );
        if (!order.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("Bạn không có quyền hủy đơn hàng này");
        }
        if (order.getStatus() != Order.Status.PROCESSING) {
            throw new IllegalStateException(
                    "Chỉ có thể hủy đơn hàng khi ở trạng thái Chờ xử lý (PROCESSING)"
            );
        }

        order.setStatus(Order.Status.CANCELLED);
        for (OrderItem item : order.getOrderItems()) {
            Book book = item.getBook();
            book.setStock(book.getStock() + item.getQuantity());
            bookRepository.save(book);
        }
        Order savedOrder = orderRepository.save(order);
        eventPublisher.publishEvent(new OrderStatusChangedEvent(savedOrder));
        return orderMapper.toDto(savedOrder);
    }

    @Override
    public PageDto<OrderDto> getAdminOrders(
            Order.Status status,
            String query,
            Pageable pageable
    ) {
        Specification<Order> spec = Specification.where(null);
        if (status != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        if (query != null && !query.isBlank()) {
            String keyword = "%" + query.trim().toLowerCase() + "%";
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("receiverName")), keyword),
                    cb.like(cb.lower(root.get("phone")), keyword),
                    cb.like(cb.lower(root.get("user").get("email")), keyword),
                    cb.equal(root.get("id").as(String.class), query.trim())
            ));
        }
        Page<Order> orderPage = orderRepository.findAll(spec, pageable);
        List<OrderDto> dtos = orderPage.getContent().stream()
                .map(orderMapper::toDto)
                .toList();
        return new PageDto<>(
                dtos,
                orderPage.getNumber(),
                orderPage.getSize(),
                orderPage.getTotalElements(),
                orderPage.getTotalPages()
        );
    }

    @Override
    public AdminStatsDto getAdminStats() {
        BigDecimal totalRevenue = orderRepository.sumTotalByStatus(Order.Status.DELIVERED);
        if (totalRevenue == null) {
            totalRevenue = BigDecimal.ZERO;
        }

        Map<String, Long> ordersByStatus = new HashMap<>();
        for (Order.Status s : Order.Status.values()) {
            ordersByStatus.put(s.name(), orderRepository.countByStatus(s));
        }

        List<Order> allOrders = orderRepository.findAll();
        Map<Long, TopBookDto> bookSales = new HashMap<>();
        for (Order o : allOrders) {
            if (o.getStatus() == Order.Status.DELIVERED) {
                for (OrderItem oi : o.getOrderItems()) {
                    Long bookId = oi.getBook().getId();
                    BigDecimal itemTotal = oi.getPrice()
                            .multiply(BigDecimal.valueOf(oi.getQuantity()));
                    TopBookDto cur = bookSales.get(bookId);
                    String author = oi.getBook() != null ? oi.getBook().getAuthor() : "";
                    if (cur == null) {
                        bookSales.put(bookId, new TopBookDto(
                                bookId, oi.getBookTitle(), author, oi.getCoverImage(),
                                oi.getQuantity(), itemTotal
                        ));
                    } else {
                        bookSales.put(bookId, new TopBookDto(
                                bookId, cur.title(), cur.author(), cur.coverImage(),
                                cur.totalSold() + oi.getQuantity(),
                                cur.totalRevenue().add(itemTotal)
                        ));
                    }
                }
            }
        }
        List<TopBookDto> topSelling = bookSales.values().stream()
                .sorted((a, b) -> Long.compare(b.totalSold(), a.totalSold()))
                .limit(5)
                .toList();

        LocalDate today = LocalDate.now();
        Map<String, DailyRevenueDto> recentDays = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            String dateString = d.toString();
            recentDays.put(dateString, new DailyRevenueDto(dateString, BigDecimal.ZERO, 0));
        }

        for (Order o : allOrders) {
            if (o.getOrderDate() != null) {
                String dateString = o.getOrderDate().toLocalDate().toString();
                if (recentDays.containsKey(dateString)) {
                    DailyRevenueDto cur = recentDays.get(dateString);
                    BigDecimal addRevenue = o.getStatus() == Order.Status.DELIVERED
                            ? o.getTotal() : BigDecimal.ZERO;
                    recentDays.put(dateString, new DailyRevenueDto(
                            dateString, cur.revenue().add(addRevenue), cur.orderCount() + 1
                    ));
                }
            }
        }

        final long bookCount = bookRepository.count();
        final long userCount = userRepository.count();

        return new AdminStatsDto(
                totalRevenue,
                ordersByStatus,
                bookCount,
                userCount,
                topSelling,
                new ArrayList<>(recentDays.values())
        );
    }

    @Override
    public List<OrderItemDto> getOrderItemsBySpecificOrder(
            Long userId,
            Long orderId,
            Pageable pageable
    ) {
        Order order = orderRepository.findById(orderId).orElseThrow(
                () -> new EntityNotFoundException("Không tìm thấy đơn hàng #" + orderId)
        );
        if (!order.getUser().getId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Bạn không có quyền xem đơn hàng này");
        }
        List<OrderItem> orderItems = orderItemRepository
                .findAllOrderItemsByOrderIdAndUserId(userId, orderId, pageable);
        return orderItemMapper.toDto(orderItems);
    }

    @Override
    public OrderItemDto getSpecificOrderItem(Long userId, Long orderId, Long id) {
        Order order = orderRepository.findById(orderId).orElseThrow(
                () -> new EntityNotFoundException("Không tìm thấy đơn hàng #" + orderId)
        );
        if (!order.getUser().getId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Bạn không có quyền xem đơn hàng này");
        }
        OrderItem orderItem = orderItemRepository
                .findOrderItemByOrderIdAndUserIdAndAndOrderItemId(userId, orderId, id);
        return orderItemMapper.toDto(orderItem);
    }

    public record OrderCreatedEvent(Order order) {}

    public record OrderStatusChangedEvent(Order order) {}
}
