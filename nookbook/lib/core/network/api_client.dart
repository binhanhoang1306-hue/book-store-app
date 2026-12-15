import 'dart:io' show SocketException;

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
      connectTimeout: const Duration(seconds: 45),
      receiveTimeout: const Duration(seconds: 45),
      sendTimeout: const Duration(seconds: 45),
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

  dio.interceptors.add(_RetryInterceptor(dio));

  return dio;
});

class _RetryInterceptor extends Interceptor {
  _RetryInterceptor(this._dio);

  static const int _maxRetries = 2;
  static const Duration _retryDelay = Duration(seconds: 2);
  static const String _retryCountKey = '_retryCount';

  final Dio _dio;

  @override
  Future<void> onError(
    DioException err,
    ErrorInterceptorHandler handler,
  ) async {
    final options = err.requestOptions;
    final retryCount = (options.extra[_retryCountKey] as int?) ?? 0;

    if (!_shouldRetry(err) || retryCount >= _maxRetries) {
      return handler.next(err);
    }

    await Future<void>.delayed(_retryDelay);
    if (options.cancelToken?.isCancelled ?? false) {
      return handler.next(err);
    }

    options.extra[_retryCountKey] = retryCount + 1;
    try {
      final response = await _dio.fetch<dynamic>(options);
      return handler.resolve(response);
    } on DioException catch (retryError) {
      return handler.next(retryError);
    }
  }

  bool _shouldRetry(DioException err) {
    if (err.requestOptions.method.toUpperCase() != 'GET') {
      return false;
    }
    if (err.requestOptions.cancelToken?.isCancelled ?? false) {
      return false;
    }
    return err.type == DioExceptionType.connectionTimeout ||
        err.type == DioExceptionType.receiveTimeout ||
        err.type == DioExceptionType.connectionError ||
        err.error is SocketException;
  }
}
