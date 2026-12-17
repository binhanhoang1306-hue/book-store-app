import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:nookbook/core/network/api_error.dart';
import 'package:nookbook/core/router/app_routes.dart';
import 'package:nookbook/theme/app_colors.dart';
import 'package:nookbook/theme/app_text_styles.dart';
import 'package:nookbook/core/utils/formatters.dart';
import 'package:nookbook/core/widgets/error_view.dart';
import 'package:nookbook/core/widgets/status_chip.dart';
import 'package:nookbook/features/admin/presentation/admin_shell.dart';
import 'package:nookbook/features/books/application/book_providers.dart';
import 'package:nookbook/features/orders/application/order_providers.dart';

/// Màn 30 "Quản trị · Tổng quan".
/// Số liệu được tính từ danh sách sách / danh mục / đơn mà API hiện có
/// (backend chưa có API thống kê, tồn kho).
class AdminDashboardPage extends ConsumerWidget {
  const AdminDashboardPage({super.key});

  bool _isToday(DateTime? d) {
    if (d == null) return false;
    final n = DateTime.now();
    return d.year == n.year && d.month == n.month && d.day == n.day;
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final books = ref.watch(booksProvider);
    const adminFilter = AdminOrderFilter();
    final orders = ref.watch(adminOrdersProvider(adminFilter));
    final stats = ref.watch(adminStatsProvider).valueOrNull;
    final now = DateTime.now();

    return Scaffold(
      body: orders.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => ErrorView(
          message: errorMessage(e),
          onRetry: () {
            ref.invalidate(adminStatsProvider);
            ref.invalidate(adminOrdersProvider(adminFilter));
            ref.invalidate(booksProvider);
          },
        ),
        data: (list) {
          final today = list.where((o) => _isToday(o.orderDate)).toList();
          final revenue = stats != null && stats['totalRevenue'] != null
              ? (stats['totalRevenue'] as num).toDouble()
              : today.fold<double>(0, (s, o) => s + o.total);
          int count(OrderStatus s) => list.where((o) => o.status == s).length;
          final processingCount =
              stats != null && stats['ordersByStatus'] != null
                  ? (stats['ordersByStatus']['PROCESSING'] as num).toInt()
                  : count(OrderStatus.processing);
          final newOrderCount = today.isEmpty ? processingCount : today.length;
          final shippingCount = stats != null && stats['ordersByStatus'] != null
              ? (stats['ordersByStatus']['SHIPPED'] as num).toInt()
              : count(OrderStatus.shipping);
          final bookCount = stats != null && stats['bookCount'] != null
              ? (stats['bookCount'] as num).toInt()
              : books.valueOrNull?.length;
          final lowStockCount = books.valueOrNull
                  ?.where((book) => book.stock > 0 && book.stock <= 5)
                  .length ??
              0;

          return ListView(
            padding: EdgeInsets.only(
              top: MediaQuery.paddingOf(context).top + 18,
              left: 20,
              right: 20,
              bottom: 24,
            ),
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text('Tổng quan', style: AppTextStyles.displaySmall()),
                  const AdminLogoutButton(),
                ],
              ),
              const SizedBox(height: 8),
              Text('Xin chào, quản trị viên',
                  style: AppTextStyles.bodyMedium()),
              const SizedBox(height: 18),
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text('Cửa hàng hôm nay', style: AppTextStyles.headline()),
                  Text(
                    '${now.day.toString().padLeft(2, '0')}/${now.month.toString().padLeft(2, '0')}',
                    style: AppTextStyles.label(
                      color: AppColors.primary,
                      weight: FontWeight.w700,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 14),
              Row(
                children: [
                  Expanded(
                    child: _StatCard(
                      icon: Icons.account_balance_wallet_outlined,
                      label: 'Doanh thu hôm nay',
                      value: formatPrice(revenue),
                      note: '${today.length} đơn trong ngày',
                      tint: true,
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: _StatCard(
                      icon: Icons.inventory_2_outlined,
                      label: 'Đơn hàng mới',
                      value: '$newOrderCount',
                      note: '$processingCount đơn đang xử lý',
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 16),
              Container(
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(20),
                  border: Border.all(color: AppColors.border),
                ),
                child: Column(
                  children: [
                    _Line(
                      'Dầu sách đang bán',
                      bookCount == null ? '—' : '$bookCount',
                    ),
                    const SizedBox(height: 10),
                    _Line('Đơn đang giao', '$shippingCount đơn'),
                    const SizedBox(height: 10),
                    _Line(
                      'Sách sắp hết hàng',
                      '$lowStockCount đầu sách',
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 24),
              Text('Cần bạn xử lý', style: AppTextStyles.headline()),
              const SizedBox(height: 12),
              Container(
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(20),
                  border: Border.all(color: AppColors.border),
                ),
                child: Column(
                  children: [
                    ListTile(
                      leading: const Icon(Icons.inventory_2_outlined),
                      title: const Text('Đơn hàng chờ xử lý'),
                      trailing: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Text('$processingCount',
                              style: const TextStyle(
                                  color: AppColors.textSecondary)),
                          const SizedBox(width: 4),
                          const Icon(Icons.chevron_right),
                        ],
                      ),
                      onTap: () => context.go(AppRoutes.adminOrders),
                    ),
                    const Divider(height: 1),
                    ListTile(
                      leading: const Icon(Icons.library_books_outlined),
                      title: const Text('Cập nhật tồn kho sách'),
                      trailing: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Text('$lowStockCount',
                              style: const TextStyle(
                                  color: AppColors.textSecondary)),
                          const SizedBox(width: 4),
                          const Icon(Icons.chevron_right),
                        ],
                      ),
                      onTap: () => context.go(AppRoutes.adminBooks),
                    ),
                  ],
                ),
              ),
            ],
          );
        },
      ),
    );
  }
}

class _StatCard extends StatelessWidget {
  const _StatCard({
    required this.icon,
    required this.label,
    required this.value,
    required this.note,
    this.tint = false,
  });

  final IconData icon;
  final String label;
  final String value;
  final String note;
  final bool tint;

  @override
  Widget build(BuildContext context) => Container(
        padding: const EdgeInsets.all(16),
        decoration: BoxDecoration(
          color: tint ? AppColors.primarySoft : Colors.white,
          borderRadius: BorderRadius.circular(20),
          border: Border.all(
              color: tint ? AppColors.primarySoft : AppColors.border),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Icon(icon, color: AppColors.primary),
            const SizedBox(height: 12),
            Text(label,
                style: const TextStyle(
                    color: AppColors.textSecondary, fontSize: 12)),
            const SizedBox(height: 4),
            FittedBox(
              fit: BoxFit.scaleDown,
              child: Text(value,
                  style: const TextStyle(
                      fontWeight: FontWeight.w800, fontSize: 20)),
            ),
            const SizedBox(height: 4),
            Text(note,
                style: const TextStyle(color: AppColors.success, fontSize: 11)),
          ],
        ),
      );
}

class _Line extends StatelessWidget {
  const _Line(this.label, this.value);

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) => Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(label, style: const TextStyle(color: AppColors.textSecondary)),
          Text(value, style: const TextStyle(fontWeight: FontWeight.w700)),
        ],
      );
}
