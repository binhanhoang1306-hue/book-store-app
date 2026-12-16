import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:nookbook/core/config/app_config.dart';
import 'package:nookbook/core/network/api_client.dart';
import 'package:nookbook/core/network/api_error.dart';
import 'package:nookbook/core/network/token_storage.dart';
import 'package:nookbook/core/utils/jwt_utils.dart';
import 'package:nookbook/features/account/application/profile_providers.dart';
import 'package:nookbook/features/auth/data/auth_repository.dart';
import 'package:nookbook/features/cart/application/cart_providers.dart';
import 'package:nookbook/features/orders/application/order_providers.dart';
import 'package:shared_preferences/shared_preferences.dart';

final authRepositoryProvider = Provider<AuthRepository>((ref) {
  if (AppConfig.useMock) return MockAuthRepository();
  return ApiAuthRepository(ref.watch(dioProvider));
});

/// Đường dẫn trước khi bị chuyển về trang đăng nhập để chuyển hướng lại.
final redirectPathProvider = StateProvider<String?>((ref) => null);

class AuthState {
  const AuthState({
    required this.initialized,
    required this.isLoggedIn,
    this.isAdmin = false,
  });

  /// false = đang đọc token đã lưu trong máy.
  final bool initialized;
  final bool isLoggedIn;

  /// Đăng nhập bằng tab "Quản trị viên" hoặc có quyền ADMIN.
  final bool isAdmin;
}

class AuthNotifier extends Notifier<AuthState> {
  static const _adminKey = 'is_admin_session';

  @override
  AuthState build() {
    _restore();
    return const AuthState(initialized: false, isLoggedIn: false);
  }

  Future<void> _restore() async {
    final token = await ref.read(tokenStorageProvider).read();
    final prefs = await SharedPreferences.getInstance();
    final loggedIn = token != null && token.isNotEmpty && isTokenValid(token);
    if (!loggedIn && token != null) {
      await ref.read(tokenStorageProvider).clear();
      await prefs.remove(_adminKey);
    }
    final roles = loggedIn ? readRoles(token) : null;
    final isAdmin = loggedIn &&
        ((prefs.getBool(_adminKey) ?? false) ||
            (roles != null && hasAdminRole(roles)));
    state = AuthState(
      initialized: true,
      isLoggedIn: loggedIn,
      isAdmin: isAdmin,
    );
  }

  /// Ném lỗi nếu đăng nhập thất bại (trang Login sẽ bắt và hiện lên).
  Future<void> login(String email, String password,
      {bool asAdmin = false}) async {
    final token = await ref
        .read(authRepositoryProvider)
        .login(email: email, password: password);

    final roles = readRoles(token);
    if (asAdmin && roles != null && !hasAdminRole(roles)) {
      throw const AppException('Tài khoản này không có quyền quản trị.');
    }

    await ref.read(tokenStorageProvider).save(token);
    final prefs = await SharedPreferences.getInstance();
    final isAdmin = asAdmin || (roles != null && hasAdminRole(roles));
    await prefs.setBool(_adminKey, isAdmin);
    state = AuthState(initialized: true, isLoggedIn: true, isAdmin: isAdmin);
    ref.read(profileProvider.notifier).onLogin(email);
  }

  Future<void> loginWithGoogle(String idToken) async {
    final token = await ref
        .read(authRepositoryProvider)
        .loginWithGoogle(idToken: idToken);

    await _completeSocialLogin(token);
  }

  Future<void> loginWithGoogleAuthorizationCode(String code) async {
    final token = await ref
        .read(authRepositoryProvider)
        .loginWithGoogleAuthorizationCode(code: code);

    await _completeSocialLogin(token);
  }

  Future<void> loginWithFacebook(String accessToken) async {
    final token = await ref
        .read(authRepositoryProvider)
        .loginWithFacebook(accessToken: accessToken);

    await _completeSocialLogin(token);
  }

  Future<void> _completeSocialLogin(String token) async {
    await ref.read(tokenStorageProvider).save(token);
    final prefs = await SharedPreferences.getInstance();
    await prefs.setBool(_adminKey, false);
    state =
        const AuthState(initialized: true, isLoggedIn: true, isAdmin: false);
    ref.read(profileProvider.notifier).fetchProfile();
  }

  Future<void> onSessionExpired() async {
    await ref.read(tokenStorageProvider).clear();
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_adminKey);
    ref.invalidate(cartProvider);
    ref.invalidate(ordersProvider);
    state = const AuthState(initialized: true, isLoggedIn: false);
  }

  Future<void> logout() async {
    await ref.read(tokenStorageProvider).clear();
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_adminKey);
    ref.invalidate(cartProvider);
    ref.invalidate(ordersProvider);
    state = const AuthState(initialized: true, isLoggedIn: false);
  }
}

final authProvider =
    NotifierProvider<AuthNotifier, AuthState>(AuthNotifier.new);
