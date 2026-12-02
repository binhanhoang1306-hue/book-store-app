import 'package:flutter/material.dart';
import 'package:nookbook/theme/app_colors.dart';

enum StatusType { success, warning, danger, neutral }

/// Chip trạng thái đơn hàng và tình trạng tồn kho.
class StatusChip extends StatelessWidget {
  const StatusChip({
    super.key,
    required this.label,
    this.type = StatusType.neutral,
  });

  final String label;
  final StatusType type;

  @override
  Widget build(BuildContext context) {
    Color bg;
    Color text;
    switch (type) {
      case StatusType.success:
        bg = AppColors.successSoft;
        text = AppColors.success;
        break;
      case StatusType.warning:
        bg = AppColors.warningSoft;
        text = AppColors.warning;
        break;
      case StatusType.danger:
        bg = AppColors.dangerSoft;
        text = AppColors.danger;
        break;
      case StatusType.neutral:
        bg = AppColors.primarySoft;
        text = AppColors.textPrimary;
        break;
    }

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(12),
      ),
      child: Text(
        label,
        style: TextStyle(
          color: text,
          fontSize: 12,
          fontWeight: FontWeight.w600,
        ),
      ),
    );
  }
}
