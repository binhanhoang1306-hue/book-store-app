import 'package:flutter/material.dart';
import 'package:nookbook/core/utils/formatters.dart';
import 'package:nookbook/theme/app_colors.dart';
import 'package:nookbook/theme/app_text_styles.dart';

/// Hiển thị giá tiền theo định dạng chuẩn Việt Nam: `129.000 ₫`, màu cam đất, in đậm.
class PriceText extends StatelessWidget {
  const PriceText({
    super.key,
    required this.price,
    this.fontSize = 16,
    this.color = AppColors.primary,
  });

  final num price;
  final double fontSize;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Text(
      formatPrice(price),
      style: AppTextStyles.price(color: color, fontSize: fontSize),
    );
  }
}
