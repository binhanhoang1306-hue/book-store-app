import 'package:dio/dio.dart';

abstract class AuthRepository {
  /// Trả về JWT token.
  Future<String> login({required String email, required String password});

  Future<void> register({
    required String email,
    required String password,
    required String repeatPassword,
    required String firstName,
    required String lastName,
    String? shippingAddress,
  });

  /// Đăng nhập bằng Google ID token.
  Future<String> loginWithGoogle({required String idToken});

  /// Đăng nhập bằng Google authorization code từ trình duyệt.
  Future<String> loginWithGoogleAuthorizationCode({required String code});

  /// Đăng nhập bằng Facebook access token.
  Future<String> loginWithFacebook({required String accessToken});

  /// Quên mật khẩu: gửi mã đặt lại mật khẩu qua email.
  Future<void> forgotPassword({required String email});

  /// Xác minh mã đặt lại mật khẩu đã gửi tới email.
  Future<void> verifyPasswordResetCode({
    required String email,
    required String code,
  });

  /// Đặt lại mật khẩu bằng mã đã xác minh.
  Future<void> resetPassword(
      {required String token,
      required String newPassword,
      required String repeatNewPassword});
}

/// Dữ liệu giả: email/mật khẩu nào cũng đăng nhập được.
/// Email bắt đầu bằng "admin" nhận token quản trị (thử đăng nhập quản trị viên).
class MockAuthRepository implements AuthRepository {
  @override
  Future<String> login(
      {required String email, required String password}) async {
    await Future.delayed(const Duration(milliseconds: 400));
    return email.toLowerCase().startsWith('admin')
        ? 'mock-admin-token'
        : 'mock-token';
  }

  @override
  Future<void> register({
    required String email,
    required String password,
    required String repeatPassword,
    required String firstName,
    required String lastName,
    String? shippingAddress,
  }) async {
    await Future.delayed(const Duration(milliseconds: 400));
  }

  @override
  Future<String> loginWithGoogle({required String idToken}) async {
    await Future.delayed(const Duration(milliseconds: 400));
    return 'mock-token';
  }

  @override
  Future<String> loginWithGoogleAuthorizationCode(
      {required String code}) async {
    await Future.delayed(const Duration(milliseconds: 400));
    return 'mock-token';
  }

  @override
  Future<String> loginWithFacebook({required String accessToken}) async {
    await Future.delayed(const Duration(milliseconds: 400));
    return 'mock-token';
  }

  @override
  Future<void> forgotPassword({required String email}) async {
    await Future.delayed(const Duration(milliseconds: 400));
  }

  @override
  Future<void> verifyPasswordResetCode({
    required String email,
    required String code,
  }) async {
    await Future.delayed(const Duration(milliseconds: 400));
    if (code != '123456') {
      throw Exception('Mã xác nhận không hợp lệ hoặc đã hết hạn');
    }
  }

  @override
  Future<void> resetPassword(
      {required String token,
      required String newPassword,
      required String repeatNewPassword}) async {
    await Future.delayed(const Duration(milliseconds: 400));
    if (token != '123456') {
      throw Exception('Mã xác nhận không hợp lệ hoặc đã hết hạn');
    }
  }
}

/// Gọi backend thật.
class ApiAuthRepository implements AuthRepository {
  ApiAuthRepository(this._dio);

  final Dio _dio;

  @override
  Future<String> login(
      {required String email, required String password}) async {
    final res = await _dio.post(
      '/auth/login',
      data: {'email': email, 'password': password},
    );
    final token = (res.data as Map<String, dynamic>)['token'];
    if (token is! String) {
      throw Exception('Phản hồi đăng nhập không có token');
    }
    return token;
  }

  @override
  Future<void> register({
    required String email,
    required String password,
    required String repeatPassword,
    required String firstName,
    required String lastName,
    String? shippingAddress,
  }) async {
    await _dio.post('/auth/registration', data: {
      'email': email,
      'password': password,
      'repeatPassword': repeatPassword,
      'firstName': firstName,
      'lastName': lastName,
      'shippingAddress': shippingAddress,
    });
  }

  @override
  Future<String> loginWithGoogle({required String idToken}) async {
    final res =
        await _dio.post('/auth/oauth/google', data: {'idToken': idToken});
    final token = (res.data as Map<String, dynamic>)['token'];
    if (token is! String) {
      throw Exception('Phản hồi đăng nhập Google không có token');
    }
    return token;
  }

  @override
  Future<String> loginWithGoogleAuthorizationCode(
      {required String code}) async {
    final res =
        await _dio.post('/auth/oauth/google/code', data: {'code': code});
    final token = (res.data as Map<String, dynamic>)['token'];
    if (token is! String) {
      throw Exception('Phản hồi đăng nhập Google không có token');
    }
    return token;
  }

  @override
  Future<String> loginWithFacebook({required String accessToken}) async {
    final res = await _dio.post(
      '/auth/oauth/facebook',
      data: {'accessToken': accessToken},
    );
    final token = (res.data as Map<String, dynamic>)['token'];
    if (token is! String) {
      throw Exception('Phản hồi đăng nhập Facebook không có token');
    }
    return token;
  }

  @override
  Future<void> forgotPassword({required String email}) async {
    await _dio.post('/auth/forgot-password', data: {'email': email});
  }

  @override
  Future<void> verifyPasswordResetCode({
    required String email,
    required String code,
  }) async {
    await _dio.post('/auth/verify-password-reset-code', data: {
      'email': email,
      'code': code,
    });
  }

  @override
  Future<void> resetPassword(
      {required String token,
      required String newPassword,
      required String repeatNewPassword}) async {
    await _dio.post('/auth/reset-password', data: {
      'token': token,
      'newPassword': newPassword,
      'repeatNewPassword': repeatNewPassword,
    });
  }
}
