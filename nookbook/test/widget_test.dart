import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:dio/dio.dart';
import 'package:nookbook/core/network/api_client.dart';
import 'package:nookbook/core/utils/formatters.dart';
import 'package:nookbook/core/utils/jwt_utils.dart';
import 'package:nookbook/core/widgets/status_chip.dart';
import 'package:nookbook/features/auth/application/auth_providers.dart';
import 'package:nookbook/features/auth/data/auth_repository.dart';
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

class FakePasswordResetAuthRepository extends MockAuthRepository {
  bool codeVerified = false;
  bool passwordReset = false;

  @override
  Future<void> forgotPassword({required String email}) async {}

  @override
  Future<void> verifyPasswordResetCode({
    required String email,
    required String code,
  }) async {
    if (email != 'reader@example.com' || code != '123456') {
      throw Exception('Mã xác nhận không hợp lệ');
    }
    codeVerified = true;
  }

  @override
  Future<void> resetPassword({
    required String token,
    required String newPassword,
    required String repeatNewPassword,
  }) async {
    if (!codeVerified || token != '123456') {
      throw Exception('Mã xác nhận chưa được kiểm tra');
    }
    passwordReset = true;
  }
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

  testWidgets(
      'password fields stay hidden until the six-digit code is verified',
      (tester) async {
    final repository = FakePasswordResetAuthRepository();
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          authRepositoryProvider.overrideWithValue(repository),
        ],
        child: const MaterialApp(home: LoginPage()),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.text('Quên mật khẩu?'));
    await tester.pumpAndSettle();

    final dialog = find.byType(AlertDialog);
    final emailField =
        find.descendant(of: dialog, matching: find.byType(TextFormField));
    await tester.enterText(emailField, 'reader@example.com');
    await tester.tap(find.text('Gửi yêu cầu'));
    await tester.pumpAndSettle();

    final resetDialog = find.byType(AlertDialog);
    var resetFields =
        find.descendant(of: resetDialog, matching: find.byType(TextFormField));
    expect(resetFields, findsOneWidget);
    var resetTextFields =
        find.descendant(of: resetDialog, matching: find.byType(TextField));
    expect(tester.widget<TextField>(resetTextFields).maxLength, 6);

    await tester.enterText(resetFields, '654321');
    await tester.tap(find.text('Xác nhận mã'));
    await tester.pumpAndSettle();
    expect(
      find.descendant(
        of: resetDialog,
        matching: find.byType(TextFormField),
      ),
      findsOneWidget,
    );

    resetFields =
        find.descendant(of: resetDialog, matching: find.byType(TextFormField));
    await tester.enterText(resetFields, '123456');
    await tester.tap(find.text('Xác nhận mã'));
    await tester.pumpAndSettle();

    resetFields =
        find.descendant(of: resetDialog, matching: find.byType(TextFormField));
    resetTextFields =
        find.descendant(of: resetDialog, matching: find.byType(TextField));
    expect(resetFields, findsNWidgets(3));
    expect(tester.widget<TextField>(resetTextFields.at(1)).obscureText, isTrue);
    expect(tester.widget<TextField>(resetTextFields.at(2)).obscureText, isTrue);

    final visibilityButtons = find.descendant(
      of: resetDialog,
      matching: find.byType(IconButton),
    );
    expect(visibilityButtons, findsNWidgets(2));
    await tester.tap(visibilityButtons.first);
    await tester.pumpAndSettle();
    expect(
        tester.widget<TextField>(resetTextFields.at(1)).obscureText, isFalse);
    await tester.tap(visibilityButtons.at(1));
    await tester.pumpAndSettle();
    expect(
        tester.widget<TextField>(resetTextFields.at(2)).obscureText, isFalse);

    await tester.enterText(resetFields.at(1), 'newpass1');
    await tester.enterText(resetFields.at(2), 'newpass1');
    await tester.tap(find.text('Đổi mật khẩu'));
    await tester.pumpAndSettle();
    expect(repository.passwordReset, isTrue);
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
