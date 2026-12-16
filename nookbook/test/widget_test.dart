import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:dio/dio.dart';
import 'package:nookbook/core/network/api_client.dart';
import 'package:nookbook/core/utils/formatters.dart';
import 'package:nookbook/core/utils/jwt_utils.dart';
import 'package:nookbook/core/widgets/status_chip.dart';
import 'package:nookbook/features/auth/presentation/login_page.dart';
import 'package:nookbook/features/books/domain/book.dart';
import 'package:nookbook/features/books/domain/book_filter.dart';
import 'package:nookbook/features/cart/application/cart_providers.dart';
import 'package:nookbook/features/cart/data/cart_repository.dart';
import 'package:nookbook/features/cart/presentation/cart_page.dart';
import 'package:nookbook/features/checkout/presentation/checkout_page.dart';
import 'package:nookbook/features/orders/domain/order.dart';

class FakeCartRepo implements CartRepository {
  @override
  Future<List<CartItem>> getItems() async => [];
  @override
  Future<void> add(int bookId, int quantity) async {}
  @override
  Future<void> updateQuantity(int itemId, int quantity) async {}
  @override
  Future<void> remove(int itemId) async {}
  @override
  Future<void> clear() async {}
}

void main() {
  test('401 only expires the session whose token was rejected', () {
    DioException unauthorized({String? authorization}) {
      final requestOptions = RequestOptions(
        path: '/users/me',
        headers: {
          if (authorization != null) 'Authorization': authorization,
        },
      );
      return DioException(
        requestOptions: requestOptions,
        response: Response(
          requestOptions: requestOptions,
          statusCode: 401,
        ),
      );
    }

    expect(isCurrentSessionUnauthorized(unauthorized(), 'current'), isFalse);
    expect(
      isCurrentSessionUnauthorized(
          unauthorized(authorization: 'Bearer old'), 'current'),
      isFalse,
    );
    expect(
      isCurrentSessionUnauthorized(
        unauthorized(authorization: 'Bearer current'),
        'current',
      ),
      isTrue,
    );
  });

  test('formatPrice thêm dấu chấm ngăn cách hàng nghìn', () {
    expect(formatPrice(129000), '129.000 ₫');
    expect(formatPrice(98000), '98.000 ₫');
    expect(formatPrice(0), '0 ₫');
  });

  test('orderCode và initials', () {
    expect(orderCode(241108), '#NB241108');
    expect(initials('Nguyễn Minh Anh'), 'NA');
  });

  test('parseOrderStatus ánh xạ đúng các trạng thái kể cả CANCELLED', () {
    expect(parseOrderStatus('PROCESSING'), OrderStatus.processing);
    expect(parseOrderStatus('SHIPPED'), OrderStatus.shipping);
    expect(parseOrderStatus('DELIVERED'), OrderStatus.delivered);
    expect(parseOrderStatus('CANCELLED'), OrderStatus.cancelled);
  });

  test('readRoles với token giả và roles thực tế', () {
    expect(hasAdminRole(readRoles('mock-admin-token')!), isTrue);
    expect(hasAdminRole(readRoles('mock-token')!), isFalse);
    expect(readRoles('khong-phai-jwt'), isNull);
  });

  test('lọc và sắp xếp sách', () {
    const books = [
      Book(id: 1, title: 'A', author: 'x', price: 100000, categoryIds: [1]),
      Book(id: 2, title: 'B', author: 'y', price: 50000, categoryIds: [2]),
      Book(id: 3, title: 'C', author: 'z', price: 150000, categoryIds: [1]),
    ];
    final byCat = applyBookFilter(
        books, const BookFilter(categoryIds: {1}), BookSort.priceAsc);
    expect(byCat.map((b) => b.id), [1, 3]);
    final capped = applyBookFilter(
        books, const BookFilter(maxPrice: 100000), BookSort.priceDesc);
    expect(capped.map((b) => b.id), [1, 2]);
  });

  testWidgets('LoginPage hiển thị các trường đăng nhập và nút OAuth',
      (tester) async {
    await tester.pumpWidget(
      const ProviderScope(
        child: MaterialApp(
          home: LoginPage(),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Đăng nhập'), findsWidgets);
    expect(find.byType(TextField), findsNWidgets(2)); // Email & Mật khẩu
    expect(find.text('Google'), findsOneWidget);
    expect(find.text('Facebook'), findsOneWidget);
  });

  testWidgets('CartPage render thành công với ProviderScope', (tester) async {
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          cartRepositoryProvider.overrideWithValue(FakeCartRepo()),
        ],
        child: const MaterialApp(
          home: CartPage(),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Giỏ hàng'), findsWidgets);
  });

  testWidgets('CheckoutPage render giao diện thanh toán', (tester) async {
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          cartRepositoryProvider.overrideWithValue(FakeCartRepo()),
        ],
        child: const MaterialApp(
          home: CheckoutPage(),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Thanh toán'), findsWidgets);
  });
}
