import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:nookbook/core/config/app_config.dart';
import 'package:nookbook/core/network/token_storage.dart';
import 'package:nookbook/features/auth/application/auth_providers.dart';

bool isCurrentSessionUnauthorized(DioException error, String? currentToken) {
  return error.response?.statusCode == 401 &&
      currentToken != null &&
      error.requestOptions.headers['Authorization'] == 'Bearer $currentToken';
}

/// Dio dùng chung: tự gắn "Authorization: Bearer <token>" nếu đã đăng nhập.
final dioProvider = Provider<Dio>((ref) {
  final dio = Dio(
    BaseOptions(
      baseUrl: AppConfig.baseUrl,
      connectTimeout: const Duration(seconds: 10),
      receiveTimeout: const Duration(seconds: 10),
      headers: {'Content-Type': 'application/json'},
    ),
  );

  dio.interceptors.add(
    InterceptorsWrapper(
      onRequest: (options, handler) async {
        final token = await ref.read(tokenStorageProvider).read();
        if (token != null && token.isNotEmpty) {
          options.headers['Authorization'] = 'Bearer $token';
        }
        handler.next(options);
      },
      onError: (DioException error, handler) async {
        if (error.response?.statusCode == 401 &&
            error.requestOptions.headers['Authorization'] is String) {
          final currentToken = await ref.read(tokenStorageProvider).read();
          if (isCurrentSessionUnauthorized(error, currentToken)) {
            await ref.read(authProvider.notifier).onSessionExpired();
          }
        }
        handler.next(error);
      },
    ),
  );

  return dio;
});
