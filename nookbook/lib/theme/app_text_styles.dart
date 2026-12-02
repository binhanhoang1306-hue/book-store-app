import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:nookbook/theme/app_colors.dart';

/// Hệ thống Typography thống nhất toàn ứng dụng NookBook:
/// - Tiêu đề, tên sách dùng font có chân Serif: Playfair Display.
/// - Nội dung, nhãn, nút dùng font không chân Sans: Inter.
/// Lưu ý: Tham số [color] mặc định là null để tự động thích ứng Light Mode và Dark Mode.
class AppTextStyles {
  AppTextStyles._();

  // --- SERIF: Playfair Display (Tiêu đề, tên sách, banner) ---
  static TextStyle displayLarge({Color? color}) =>
      GoogleFonts.playfairDisplay(
        fontSize: 32,
        fontWeight: FontWeight.w700,
        color: color,
        height: 1.25,
      );

  static TextStyle displayMedium({Color? color}) =>
      GoogleFonts.playfairDisplay(
        fontSize: 26,
        fontWeight: FontWeight.w700,
        color: color,
        height: 1.25,
      );

  static TextStyle displaySmall({Color? color}) =>
      GoogleFonts.playfairDisplay(
        fontSize: 22,
        fontWeight: FontWeight.w700,
        color: color,
        height: 1.3,
      );

  static TextStyle headline({Color? color}) =>
      GoogleFonts.playfairDisplay(
        fontSize: 20,
        fontWeight: FontWeight.w700,
        color: color,
        height: 1.3,
      );

  static TextStyle titleSerif({Color? color}) =>
      GoogleFonts.playfairDisplay(
        fontSize: 16,
        fontWeight: FontWeight.w700,
        color: color,
        height: 1.35,
      );

  // --- SANS: Inter (Nội dung, nút, mô tả, nhãn) ---
  static TextStyle bodyLarge({Color? color}) =>
      GoogleFonts.inter(
        fontSize: 16,
        fontWeight: FontWeight.w400,
        color: color,
        height: 1.5,
      );

  static TextStyle bodyMedium({Color? color}) =>
      GoogleFonts.inter(
        fontSize: 14,
        fontWeight: FontWeight.w400,
        color: color,
        height: 1.45,
      );

  static TextStyle bodySmall({Color? color}) =>
      GoogleFonts.inter(
        fontSize: 12,
        fontWeight: FontWeight.w400,
        color: color,
        height: 1.4,
      );

  static TextStyle label({Color? color, FontWeight weight = FontWeight.w600}) =>
      GoogleFonts.inter(
        fontSize: 14,
        fontWeight: weight,
        color: color,
      );

  static TextStyle button({Color color = Colors.white}) =>
      GoogleFonts.inter(
        fontSize: 15,
        fontWeight: FontWeight.w600,
        color: color,
      );

  static TextStyle price({Color color = AppColors.primary, double fontSize = 16}) =>
      GoogleFonts.inter(
        fontSize: fontSize,
        fontWeight: FontWeight.w700,
        color: color,
      );
}
