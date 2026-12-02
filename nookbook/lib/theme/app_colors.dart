import 'package:flutter/material.dart';

/// Bảng màu thống nhất toàn ứng dụng NookBook (rút ra chuẩn xác từ mockup 01–40).
class AppColors {
  AppColors._();

  /// Nền chính: kem nhạt ấm áp (~#FAF6F0)
  static const Color background = Color(0xFFFAF6F0);

  /// Màu nhấn / nút chính: cam đất (~#C4532D)
  static const Color primary = Color(0xFFC4532D);

  /// Nền thẻ nhấn / banner / badge: đào nhạt (~#F3E5DA)
  static const Color primarySoft = Color(0xFFF3E5DA);
  static const Color cardTint = Color(0xFFF3E5DA);

  /// Thẻ trắng / nền card thông thường
  static const Color surface = Colors.white;
  static const Color card = Colors.white;

  /// Đường viền rất nhạt
  static const Color border = Color(0xFFE8E2D9);
  static const Color divider = Color(0xFFEFEBE4);

  /// Chữ chính: nâu đen sâu (~#2B2420)
  static const Color textPrimary = Color(0xFF2B2420);

  /// Chữ phụ: xám nâu (~#7D7571)
  static const Color textSecondary = Color(0xFF7D7571);

  /// Chữ mờ / placeholder
  static const Color textHint = Color(0xFFA8A19B);

  /// Trạng thái: Thành công / Còn hàng / Đang bán
  static const Color success = Color(0xFF2E7D32);
  static const Color successSoft = Color(0xFFE8F5E9);

  /// Trạng thái: Nguy hiểm / Hết hàng / Đã hủy
  static const Color danger = Color(0xFFC62828);
  static const Color dangerSoft = Color(0xFFFFEBEE);

  /// Trạng thái: Cảnh báo / Chờ xử lý / Đang giao
  static const Color warning = Color(0xFFE65100);
  static const Color warningSoft = Color(0xFFFFF3E0);

  /// Sao đánh giá
  static const Color star = Color(0xFFE67E22);

  /// Khung xương (skeleton loading)
  static const Color skeleton = Color(0xFFECE6DF);
}
