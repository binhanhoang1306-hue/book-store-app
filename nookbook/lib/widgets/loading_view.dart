import 'package:flutter/material.dart';
import 'package:nookbook/core/widgets/skeleton.dart';
import 'package:nookbook/theme/app_colors.dart';
import 'package:nookbook/theme/app_text_styles.dart';

/// Màn 40: Giao diện đang tải nội dung với hiệu ứng khung xám (Skeleton/Shimmer).
class LoadingView extends StatelessWidget {
  const LoadingView({super.key, this.message = 'Đang mở những trang sách mới...'});

  final String message;

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      physics: const NeverScrollableScrollPhysics(),
      padding: const EdgeInsets.fromLTRB(20, 16, 20, 24),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Skeleton(height: 180, radius: 24),
          const SizedBox(height: 20),
          const Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Skeleton(width: 56, height: 56, radius: 18),
              Skeleton(width: 56, height: 56, radius: 18),
              Skeleton(width: 56, height: 56, radius: 18),
              Skeleton(width: 56, height: 56, radius: 18),
            ],
          ),
          const SizedBox(height: 24),
          const Skeleton(width: 160, height: 22, radius: 8),
          const SizedBox(height: 16),
          const Row(
            children: [
              Expanded(child: Skeleton(height: 160, radius: 20)),
              SizedBox(width: 16),
              Expanded(child: Skeleton(height: 160, radius: 20)),
            ],
          ),
          const SizedBox(height: 12),
          const Row(
            children: [
              Expanded(child: Skeleton(height: 14, radius: 6)),
              SizedBox(width: 16),
              Expanded(child: Skeleton(height: 14, radius: 6)),
            ],
          ),
          const SizedBox(height: 28),
          Center(
            child: Text(
              message,
              style: AppTextStyles.bodySmall(color: AppColors.textSecondary),
            ),
          ),
        ],
      ),
    );
  }
}
