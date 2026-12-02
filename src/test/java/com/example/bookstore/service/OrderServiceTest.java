package com.example.bookstore.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.bookstore.dto.admin.AdminStatsDto;
import com.example.bookstore.dto.order.OrderDto;
import com.example.bookstore.dto.order.OrderRequestDto;
import com.example.bookstore.dto.order.OrderUpdateRequestDto;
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
import com.example.bookstore.service.impl.OrderServiceImpl;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private ShoppingCartRepository shoppingCartRepository;
    @Mock
    private ShoppingCartService shoppingCartService;
    @Mock
    private BookRepository bookRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private OrderMapper orderMapper;
    @Mock
    private OrderItemMapper orderItemMapper;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private OrderServiceImpl orderService;

    private User user;
    private Book book;
    private CartItem cartItem;
    private ShoppingCart cart;
    private Order order;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setEmail("user@bookapp.com");

        book = new Book();
        book.setId(10L);
        book.setTitle("Nhà giả kim");
        book.setPrice(BigDecimal.valueOf(129000));
        book.setStock(15);

        cartItem = new CartItem();
        cartItem.setId(100L);
        cartItem.setBook(book);
        cartItem.setQuantity(2);

        cart = new ShoppingCart();
        cart.setId(1L);
        cart.setUser(user);
        cart.setCartItems(new HashSet<>(Set.of(cartItem)));

        order = new Order();
        order.setId(200L);
        order.setUser(user);
        order.setStatus(Order.Status.PROCESSING);
        order.setTotal(BigDecimal.valueOf(258000));
        order.setShippingFee(BigDecimal.valueOf(25000));

        final OrderItem orderItem = new OrderItem();
        orderItem.setId(300L);
        orderItem.setOrder(order);
        orderItem.setBook(book);
        orderItem.setQuantity(2);
        orderItem.setPrice(BigDecimal.valueOf(129000));
        order.setOrderItems(Set.of(orderItem));
    }

    @Test
    @DisplayName("Place order: stock is deducted, shopping cart cleared")
    void createOrder_ValidCart_DeductsStockAndClearsCart() {
        final OrderRequestDto requestDto = new OrderRequestDto(
                "28 Nguyễn Trãi, TP.HCM", "Minh Anh", "0901234567",
                Order.PaymentMethod.COD, null);

        when(shoppingCartRepository.findById(1L)).thenReturn(Optional.of(cart));
        when(orderMapper.initOrder(cart, requestDto)).thenReturn(order);
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        final OrderDto responseDto = new OrderDto(
                200L, 1L, Set.of(), null, BigDecimal.valueOf(258000), "PROCESSING");
        when(orderMapper.toDto(order)).thenReturn(responseDto);

        final OrderDto actual = orderService.createOrder(user, requestDto);

        assertNotNull(actual);
        assertEquals(13, book.getStock());
        verify(bookRepository).save(book);
        verify(shoppingCartService).clearShoppingCart(1L);
    }

    @Test
    @DisplayName("Place order: throws exception when book stock is insufficient")
    void createOrder_InsufficientStock_ThrowsIllegalArgumentException() {
        book.setStock(1);
        final OrderRequestDto requestDto = new OrderRequestDto("28 Nguyễn Trãi, TP.HCM");

        when(shoppingCartRepository.findById(1L)).thenReturn(Optional.of(cart));

        assertThrows(IllegalArgumentException.class, () ->
                orderService.createOrder(user, requestDto));
    }

    @Test
    @DisplayName("Cancel order: restores stock when order status is PROCESSING")
    void cancelOrder_ProcessingOrder_RestoresStock() {
        when(orderRepository.findById(200L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        final OrderDto responseDto = new OrderDto(
                200L, 1L, Set.of(), null, BigDecimal.valueOf(258000), "CANCELLED");
        when(orderMapper.toDto(order)).thenReturn(responseDto);

        final OrderDto actual = orderService.cancelOrder(user, 200L);

        assertEquals("CANCELLED", actual.status());
        assertEquals(17, book.getStock());
        verify(bookRepository).save(book);
    }

    @Test
    @DisplayName("Cancel order: throws IllegalStateException when order is already SHIPPED")
    void cancelOrder_ShippedOrder_ThrowsIllegalStateException() {
        order.setStatus(Order.Status.SHIPPED);
        when(orderRepository.findById(200L)).thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class, () ->
                orderService.cancelOrder(user, 200L));
    }

    @Test
    @DisplayName("Admin update status: valid transition PROCESSING -> SHIPPED")
    void updateOrderStatus_ValidTransition_UpdatesStatus() {
        final OrderUpdateRequestDto updateDto = new OrderUpdateRequestDto("SHIPPED");

        when(orderRepository.findById(200L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        final OrderDto responseDto = new OrderDto(
                200L, 1L, Set.of(), null, BigDecimal.valueOf(258000), "SHIPPED");
        when(orderMapper.toDto(order)).thenReturn(responseDto);

        final OrderDto actual = orderService.updateOrder(200L, updateDto);

        assertEquals("SHIPPED", actual.status());
    }

    @Test
    @DisplayName("Admin get stats: returns store statistics")
    void getStats_ReturnsAggregatedStats() {
        when(orderRepository.sumTotalByStatus(Order.Status.DELIVERED))
                .thenReturn(BigDecimal.valueOf(1500000));
        when(orderRepository.countByStatus(any(Order.Status.class))).thenReturn(1L);
        when(orderRepository.findAll()).thenReturn(List.of());
        when(bookRepository.count()).thenReturn(30L);
        when(userRepository.count()).thenReturn(15L);

        final AdminStatsDto stats = orderService.getAdminStats();

        assertNotNull(stats);
        assertEquals(BigDecimal.valueOf(1500000), stats.totalRevenue());
        assertEquals(30L, stats.bookCount());
        assertEquals(15L, stats.userCount());
    }
}
