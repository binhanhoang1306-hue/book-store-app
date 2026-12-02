import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:nookbook/core/router/app_routes.dart';
import 'package:nookbook/core/widgets/app_toast.dart';
import 'package:nookbook/features/auth/application/auth_providers.dart';
import 'package:nookbook/features/books/domain/book.dart';
import 'package:nookbook/features/books/presentation/widgets/book_cover.dart';
import 'package:nookbook/features/cart/application/cart_providers.dart';
import 'package:nookbook/features/favorites/application/favorites_providers.dart';
import 'package:nookbook/theme/app_colors.dart';
import 'package:nookbook/theme/app_text_styles.dart';
import 'package:nookbook/widgets/price_text.dart';

/// Thẻ sách chuẩn mực theo mockup 03 & ảnh 3:
/// - Ảnh bìa bo góc với nền cardTint
/// - Góc trên phải: Nút tim yêu thích
/// - Góc dưới phải: Nút tròn màu cam đất với icon "+" để THÊM VÀO GIỎ HÀNG NGAY
/// - Đánh giá sao (⭐ 4.5)
/// - Tiêu đề font Playfair Display (Serif)
/// - Tác giả font Inter
/// - Giá tiền in đậm màu cam đất
class BookCard extends ConsumerWidget {
  const BookCard({
    super.key,
    required this.book,
    required this.onTap,
  });

  final Book book;
  final VoidCallback onTap;

  Future<void> _quickAddToCart(BuildContext context, WidgetRef ref) async {
    final auth = ref.read(authProvider);
    if (!auth.isLoggedIn) {
      AppToast.error(
        context,
        title: 'Bạn cần đăng nhập',
        message: 'Đăng nhập để thêm sách vào giỏ hàng.',
        actionLabel: 'Đăng nhập',
        onAction: () => context.push(AppRoutes.login),
      );
      return;
    }

    try {
      await ref.read(cartProvider.notifier).add(book, quantity: 1);
      if (context.mounted) {
        AppToast.success(
          context,
          title: 'Đã thêm vào giỏ',
          message: book.title,
          actionLabel: 'Xem giỏ',
          onAction: () => context.go(AppRoutes.cart),
        );
      }
    } catch (e) {
      if (context.mounted) {
        AppToast.error(
          context,
          title: 'Chưa thể thêm vào giỏ',
          message: '$e',
        );
      }
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final isFavorite = ref.watch(favoritesProvider).contains(book.id);
    final isDark = Theme.of(context).brightness == Brightness.dark;

    return InkWell(
      borderRadius: BorderRadius.circular(20),
      onTap: onTap,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // Khung ảnh bìa + nút tim + nút thêm giỏ "+"
          Container(
            height: 168,
            width: double.infinity,
            padding: const EdgeInsets.all(10),
            decoration: BoxDecoration(
              color: isDark ? const Color(0xFF2C2521) : AppColors.cardTint,
              borderRadius: BorderRadius.circular(20),
            ),
            child: Stack(
              clipBehavior: Clip.none,
              children: [
                Center(
                  child: BookCover(book: book, height: 144),
                ),
                // Nút yêu thích ở góc trên phải
                Positioned(
                  right: 0,
                  top: 0,
                  child: Material(
                    color: Colors.white.withValues(alpha: 0.9),
                    shape: const CircleBorder(),
                    elevation: 1,
                    child: InkWell(
                      customBorder: const CircleBorder(),
                      onTap: () =>
                          ref.read(favoritesProvider.notifier).toggle(book.id),
                      child: Padding(
                        padding: const EdgeInsets.all(6),
                        child: Icon(
                          isFavorite ? Icons.favorite : Icons.favorite_border,
                          size: 18,
                          color: isFavorite
                              ? AppColors.primary
                              : AppColors.textSecondary,
                        ),
                      ),
                    ),
                  ),
                ),
                // NÚT TRÒN "+" THÊM VÀO GIỎ HÀNG Ở GÓC DƯỚI PHẢI NHƯ ẢNH 3
                Positioned(
                  right: 2,
                  bottom: 2,
                  child: Material(
                    color: AppColors.primary,
                    shape: const CircleBorder(),
                    elevation: 2,
                    child: InkWell(
                      customBorder: const CircleBorder(),
                      onTap: () => _quickAddToCart(context, ref),
                      child: const Padding(
                        padding: EdgeInsets.all(7),
                        child: Icon(
                          Icons.add,
                          size: 18,
                          color: Colors.white,
                        ),
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 10),
          // Đánh giá sao nếu có
          if (book.rating != null) ...[
            Row(
              children: [
                const Icon(Icons.star, size: 14, color: AppColors.star),
                const SizedBox(width: 4),
                Text(
                  '${book.rating!.toStringAsFixed(1)} ',
                  style: const TextStyle(
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                    color: AppColors.star,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 4),
          ],
          // Tên sách (font Playfair Display)
          Text(
            book.title,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: AppTextStyles.titleSerif(),
          ),
          const SizedBox(height: 2),
          // Tác giả (font Inter)
          Text(
            book.author.isEmpty ? 'Nhiều tác giả' : book.author,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: AppTextStyles.bodySmall(),
          ),
          const SizedBox(height: 6),
          // Giá tiền (màu cam đất, in đậm)
          PriceText(price: book.price),
        ],
      ),
    );
  }
}
