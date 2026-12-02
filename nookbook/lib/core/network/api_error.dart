import 'package:dio/dio.dart';

/// Lỗi do app tự tạo, đã có sẵn câu tiếng Việt để hiện cho người dùng.
class AppException implements Exception {
  const AppException(this.message);
  final String message;
  @override
  String toString() => message;
}

/// Đổi lỗi kỹ thuật thành câu tiếng Việt để hiện cho người dùng.
String errorMessage(Object error) {
  if (error is AppException) return error.message;
  if (error is DioException) {
    final data = error.response?.data;
    if (data is Map) {
      if (data['errors'] is List && (data['errors'] as List).isNotEmpty) {
        return (data['errors'] as List).map((e) => e.toString()).join('\n');
      }
      if (data['message'] != null && data['message'].toString().isNotEmpty) {
        return data['message'].toString();
      }
      if (data['error'] != null && data['error'].toString().isNotEmpty) {
        return data['error'].toString();
      }
    }
    final status = error.response?.statusCode;
    if (status == 400) return 'Yêu cầu không hợp lệ. Vui lòng kiểm tra lại thông tin.';
    if (status == 401) return 'Bạn chưa đăng nhập hoặc phiên đã hết hạn.';
    if (status == 403) return 'Bạn không có quyền thực hiện thao tác này.';
    if (status == 404) return 'Không tìm thấy dữ liệu yêu cầu.';
    if (status == 409) return 'Xung đột dữ liệu. Vui lòng thử lại sau.';
    if (status == 422) return 'Dữ liệu không thể xử lý. Vui lòng kiểm tra lại.';
    if (error.type == DioExceptionType.connectionError ||
        error.type == DioExceptionType.connectionTimeout ||
        error.type == DioExceptionType.receiveTimeout) {
      return 'Không kết nối được máy chủ. Hãy kiểm tra backend và địa chỉ API.';
    }
  }
  return 'Đã có lỗi xảy ra. Vui lòng thử lại.';
}
