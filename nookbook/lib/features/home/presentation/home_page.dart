import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:nookbook/app.dart';
import 'package:nookbook/core/network/api_error.dart';
import 'package:nookbook/core/router/app_routes.dart';
import 'package:nookbook/core/widgets/error_view.dart';
import 'package:nookbook/features/books/application/book_providers.dart';
import 'package:nookbook/features/books/domain/book_category.dart';
import 'package:nookbook/features/books/presentation/widgets/book_grid.dart';
import 'package:nookbook/features/categories/presentation/category_icons.dart';
import 'package:nookbook/features/favorites/application/favorites_providers.dart';
import 'package:nookbook/features/notifications/application/notification_providers.dart';
import 'package:nookbook/theme/app_colors.dart';
import 'package:nookbook/theme/app_text_styles.dart';
import 'package:nookbook/widgets/search_bar_field.dart';
import 'package:nookbook/widgets/section_header.dart';

class HomePage extends ConsumerStatefulWidget {
  const HomePage({super.key});

  @override
  ConsumerState<HomePage> createState() => _HomePageState();
}

class _HomePageState extends ConsumerState<HomePage> {
  final _scrollController = ScrollController();

  @override
  void initState() {
    super.initState();
  }

  @override
  void dispose() {
    _scrollController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final paginated = ref.watch(paginatedBooksProvider(null));
    final isDark = ref.watch(themeModeProvider) == ThemeMode.dark;
    final favoriteIds = ref.watch(favoritesProvider);
    final categories =
        ref.watch(categoriesProvider).valueOrNull ?? const <BookCategory>[];
    final unread = ref.watch(unreadCountProvider);

    return Scaffold(
      body: SafeArea(
        child: paginated.when(
          loading: () => const Center(child: CircularProgressIndicator()),
          error: (e, _) => ErrorView(
            message: errorMessage(e),
            onRetry: () => ref.invalidate(paginatedBooksProvider(null)),
          ),
          data: (data) {
            final list = data.content;
            return ListView(
              controller: _scrollController,
              padding: const EdgeInsets.fromLTRB(20, 16, 20, 24),
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Chào buổi sáng',
                          style: AppTextStyles.bodySmall(
                            color: AppColors.textSecondary,
                          ),
                        ),
                        Text('NookBook', style: AppTextStyles.displaySmall()),
                      ],
                    ),
                    Row(
                      children: [
                        IconButton(
                          onPressed: () {
                            final current = ref.read(themeModeProvider);
                            ref.read(themeModeProvider.notifier).setThemeMode(
                                current == ThemeMode.dark
                                    ? ThemeMode.light
                                    : ThemeMode.dark);
                          },
                          icon: Icon(
                            isDark
                                ? Icons.light_mode_outlined
                                : Icons.nightlight_outlined,
                            size: 21,
                          ),
                        ),
                        IconButton(
                          onPressed: () => context.push(AppRoutes.notifications),
                          icon: Stack(
                            clipBehavior: Clip.none,
                            children: [
                              const Icon(Icons.notifications_none),
                              if (unread > 0)
                                Positioned(
                                  right: -1,
                                  top: -1,
                                  child: Container(
                                    width: 8,
                                    height: 8,
                                    decoration: const BoxDecoration(
                                      color: AppColors.primary,
                                      shape: BoxShape.circle,
                                    ),
                                  ),
                                ),
                            ],
                          ),
                        ),
                        InkWell(
                          borderRadius: BorderRadius.circular(16),
                          onTap: () => context.go(AppRoutes.account),
                          child: const CircleAvatar(
                            radius: 16,
                            backgroundColor: AppColors.textPrimary,
                            child: Icon(Icons.person, color: Colors.white, size: 18),
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                SearchBarField(
                  readOnly: true,
                  onTap: () => context.push(AppRoutes.search),
                ),
                const SizedBox(height: 20),
                const _ClubBanner(),
                const SizedBox(height: 20),
                _QuickCategories(categories: categories),
                const SizedBox(height: 24),
                SectionHeader(
                  title: 'Sách được yêu thích',
                  onAction: () => context.go(AppRoutes.categoryBooks),
                ),
                const SizedBox(height: 12),
                BookGrid(books: list.take(12).toList()),
                if (list.any((book) => favoriteIds.contains(book.id))) ...[
                  const SizedBox(height: 28),
                  SectionHeader(
                    title: 'Sách yêu thích',
                    onAction: () => context.go(AppRoutes.favorites),
                  ),
                  const SizedBox(height: 12),
                  BookGrid(
                    books: list
                        .where((book) => favoriteIds.contains(book.id))
                        .take(12)
                        .toList(),
                  ),
                ],
              ],
            );
          },
        ),
      ),
    );
  }
}

/// Banner NookBook Club (chuẩn theo ảnh 4).
class _ClubBanner extends StatelessWidget {
  const _ClubBanner();

  @override
  Widget build(BuildContext context) {
    return InkWell(
      borderRadius: BorderRadius.circular(24),
      onTap: () => context.go(AppRoutes.categoryBooks),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(24),
        child: Container(
          width: double.infinity,
          decoration: const BoxDecoration(
            color: Color(0xFF2D3A30),
          ),
          child: Stack(
            children: [
              // Ảnh nền thư viện mờ bên dưới
              Positioned(
                right: 0,
                bottom: 0,
                left: 0,
                height: 90,
                child: Opacity(
                  opacity: 0.25,
                  child: Image.asset(
                    'assets/images/banner_right.png',
                    fit: BoxFit.cover,
                    errorBuilder: (_, __, ___) => const SizedBox.shrink(),
                  ),
                ),
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(22, 24, 22, 22),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'NOOKBOOK CLUB',
                      style: AppTextStyles.label(
                        color: const Color(0xFFE5C99E),
                        weight: FontWeight.w700,
                      ).copyWith(fontSize: 11, letterSpacing: 1.5),
                    ),
                    const SizedBox(height: 10),
                    Text(
                      'Đọc nhiều hơn, chi ít hơn.',
                      style: AppTextStyles.displayMedium(color: Colors.white),
                    ),
                    const SizedBox(height: 10),
                    Text(
                      'Giảm 20% cho đơn đầu tiên và miễn phí giao hàng với đơn từ 299.000đ.',
                      style: AppTextStyles.bodyMedium(
                        color: Colors.white.withValues(alpha: 0.85),
                      ),
                    ),
                    const SizedBox(height: 18),
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 20,
                        vertical: 11,
                      ),
                      decoration: BoxDecoration(
                        color: const Color(0xFFE8D0A7),
                        borderRadius: BorderRadius.circular(24),
                      ),
                      child: Text(
                        'Nhận ưu đãi',
                        style: AppTextStyles.label(
                          color: AppColors.textPrimary,
                          weight: FontWeight.w700,
                        ).copyWith(fontSize: 13),
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _QuickCategories extends StatelessWidget {
  const _QuickCategories({required this.categories});

  final List<BookCategory> categories;

  @override
  Widget build(BuildContext context) {
    final items = <(IconData, String, String)>[
      for (final c in categories.take(3))
        (
          categoryIcon(c.name),
          c.name,
          Uri(
            path: AppRoutes.categoryBooks,
            queryParameters: {'id': '${c.id}', 'name': c.name},
          ).toString(),
        ),
      (Icons.grid_view_outlined, 'Tất cả', AppRoutes.categories),
    ];
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        for (final (icon, label, route) in items)
          InkWell(
            borderRadius: BorderRadius.circular(18),
            onTap: () => context.go(route),
            child: SizedBox(
              width: 72,
              child: Column(
                children: [
                  Container(
                    width: 56,
                    height: 56,
                    decoration: BoxDecoration(
                      color: AppColors.primarySoft,
                      borderRadius: BorderRadius.circular(18),
                    ),
                    child: Icon(icon, color: AppColors.primary),
                  ),
                  const SizedBox(height: 8),
                  Text(
                    label,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: AppTextStyles.bodySmall(),
                  ),
                ],
              ),
            ),
          ),
      ],
    );
  }
}
