import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:nookbook/core/config/app_config.dart';
import 'package:nookbook/core/network/api_client.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// Thông tin người dùng.
class UserProfile {
  const UserProfile({
    this.name = '',
    this.email = '',
    this.phone = '',
    this.address = '',
    this.linkedProviders = const {},
    this.hasPassword = false,
  });

  final String name;
  final String email;
  final String phone;
  final String address;
  final Set<String> linkedProviders;
  final bool hasPassword;

  String get displayName {
    if (name.isNotEmpty) return name;
    if (email.contains('@')) return email.split('@').first;
    return 'Bạn đọc NookBook';
  }

  bool get hasShippingInfo => name.isNotEmpty && address.isNotEmpty;

  /// Chuỗi gửi lên backend ở trường shippingAddress: "Tên · SĐT · Địa chỉ".
  String get shippingAddress =>
      [name, phone, address].where((e) => e.isNotEmpty).join(' · ');

  UserProfile copyWith({
    String? name,
    String? email,
    String? phone,
    String? address,
    Set<String>? linkedProviders,
    bool? hasPassword,
  }) =>
      UserProfile(
        name: name ?? this.name,
        email: email ?? this.email,
        phone: phone ?? this.phone,
        address: address ?? this.address,
        linkedProviders: linkedProviders ?? this.linkedProviders,
        hasPassword: hasPassword ?? this.hasPassword,
      );
}

class ProfileNotifier extends Notifier<UserProfile> {
  static const _kName = 'profile_name';
  static const _kEmail = 'profile_email';
  static const _kPhone = 'profile_phone';
  static const _kAddress = 'profile_address';

  @override
  UserProfile build() {
    _load();
    return const UserProfile();
  }

  Future<void> _load() async {
    final p = await SharedPreferences.getInstance();
    state = UserProfile(
      name: p.getString(_kName) ?? '',
      email: p.getString(_kEmail) ?? '',
      phone: p.getString(_kPhone) ?? '',
      address: p.getString(_kAddress) ?? '',
    );
    if (!AppConfig.useMock) {
      await fetchProfile();
    }
  }

  Future<void> fetchProfile() async {
    if (AppConfig.useMock) return;
    try {
      final dio = ref.read(dioProvider);
      final res = await dio.get('/users/me');
      final data = res.data as Map<String, dynamic>;
      final firstName = data['firstName'] as String? ?? '';
      final lastName = data['lastName'] as String? ?? '';
      final fullName = '$lastName $firstName'.trim();
      final email = data['email'] as String? ?? '';
      final phone = data['phone'] as String? ?? '';
      final address = data['shippingAddress'] as String? ?? '';
      final methodsResponse = await dio.get('/users/me/auth-methods');
      final methods = methodsResponse.data as Map<String, dynamic>;
      final providers = methods['providers'] is List
          ? (methods['providers'] as List).whereType<String>().toSet()
          : <String>{};

      state = UserProfile(
        name: fullName.isNotEmpty ? fullName : state.name,
        email: email.isNotEmpty ? email : state.email,
        phone: phone.isNotEmpty ? phone : state.phone,
        address: address.isNotEmpty ? address : state.address,
        linkedProviders: providers,
        hasPassword: methods['hasPassword'] as bool? ?? false,
      );
      await _save();
    } catch (_) {}
  }

  Future<void> _save() async {
    final p = await SharedPreferences.getInstance();
    await p.setString(_kName, state.name);
    await p.setString(_kEmail, state.email);
    await p.setString(_kPhone, state.phone);
    await p.setString(_kAddress, state.address);
  }

  Future<void> update(UserProfile value) async {
    state = value;
    await _save();
    if (!AppConfig.useMock) {
      try {
        final dio = ref.read(dioProvider);
        final parts = value.name.trim().split(RegExp(r'\s+'));
        final firstName = parts.isNotEmpty ? parts.last : '';
        final lastName = parts.length > 1
            ? parts.sublist(0, parts.length - 1).join(' ')
            : '';
        await dio.put(
          '/users/me',
          data: {
            'firstName': firstName,
            'lastName': lastName,
            'phone': value.phone,
            'shippingAddress': value.address,
          },
        );
      } catch (_) {}
    }
  }

  Future<void> changePassword({
    required String oldPassword,
    required String newPassword,
    required String repeatNewPassword,
  }) async {
    if (AppConfig.useMock) {
      await Future.delayed(const Duration(milliseconds: 300));
      return;
    }
    final dio = ref.read(dioProvider);
    await dio.put(
      '/users/me/password',
      data: {
        'currentPassword': oldPassword,
        'newPassword': newPassword,
        'repeatNewPassword': repeatNewPassword,
      },
    );
    await refreshAuthMethods();
  }

  Future<void> setPassword({
    required String password,
    required String repeatPassword,
  }) async {
    if (AppConfig.useMock) {
      state = state.copyWith(
        hasPassword: true,
        linkedProviders: {...state.linkedProviders, 'LOCAL'},
      );
      return;
    }
    final dio = ref.read(dioProvider);
    await dio.post(
      '/users/me/password',
      data: {'password': password, 'repeatPassword': repeatPassword},
    );
    await refreshAuthMethods();
  }

  Future<void> linkFacebook(String accessToken) async {
    if (AppConfig.useMock) {
      state = state.copyWith(
        linkedProviders: {...state.linkedProviders, 'FACEBOOK'},
      );
      return;
    }
    final dio = ref.read(dioProvider);
    await dio.post('/users/me/oauth/facebook', data: {'token': accessToken});
    await refreshAuthMethods();
  }

  Future<void> linkGoogleIdToken(String idToken) async {
    if (AppConfig.useMock) {
      state = state.copyWith(
        linkedProviders: {...state.linkedProviders, 'GOOGLE'},
      );
      return;
    }
    final dio = ref.read(dioProvider);
    await dio.post('/users/me/oauth/google', data: {'token': idToken});
    await refreshAuthMethods();
  }

  Future<void> linkGoogleAuthorizationCode(String code) async {
    if (AppConfig.useMock) {
      state = state.copyWith(
        linkedProviders: {...state.linkedProviders, 'GOOGLE'},
      );
      return;
    }
    final dio = ref.read(dioProvider);
    await dio.post('/users/me/oauth/google/code', data: {'code': code});
    await refreshAuthMethods();
  }

  Future<void> refreshAuthMethods() async {
    if (AppConfig.useMock) return;
    final dio = ref.read(dioProvider);
    final response = await dio.get('/users/me/auth-methods');
    final methods = response.data as Map<String, dynamic>;
    final providers = methods['providers'] is List
        ? (methods['providers'] as List).whereType<String>().toSet()
        : <String>{};
    state = state.copyWith(
      linkedProviders: providers,
      hasPassword: methods['hasPassword'] as bool? ?? false,
    );
  }

  /// Gọi sau khi đăng nhập: nếu là tài khoản khác thì bỏ thông tin của người trước.
  Future<void> onLogin(String email) async {
    if (state.email.toLowerCase() != email.toLowerCase()) {
      state = UserProfile(email: email);
      await _save();
    }
    fetchProfile();
  }

  /// Gọi sau khi đăng ký thành công (Họ + Tên, địa chỉ nhập lúc đăng ký).
  Future<void> onRegister({
    required String lastName,
    required String firstName,
    required String email,
    String? address,
  }) async {
    state = UserProfile(
      name: '$lastName $firstName'.trim(),
      email: email,
      address: address ?? '',
      linkedProviders: const {'LOCAL'},
      hasPassword: true,
    );
    await _save();
  }

  Future<void> clear() async {
    state = const UserProfile();
    final p = await SharedPreferences.getInstance();
    await p.remove(_kName);
    await p.remove(_kEmail);
    await p.remove(_kPhone);
    await p.remove(_kAddress);
  }
}

final profileProvider = NotifierProvider<ProfileNotifier, UserProfile>(
  ProfileNotifier.new,
);
