import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:nookbook/core/network/api_error.dart';
import 'package:nookbook/core/router/app_routes.dart';
import 'package:nookbook/core/utils/formatters.dart';
import 'package:nookbook/core/widgets/app_toast.dart';
import 'package:nookbook/core/widgets/confirm_dialog.dart';
import 'package:nookbook/core/widgets/error_view.dart';
import 'package:nookbook/core/widgets/status_chip.dart';
import 'package:nookbook/features/orders/application/order_providers.dart';
import 'package:nookbook/features/orders/domain/order.dart';
import 'package:nookbook/theme/app_colors.dart';
import 'package:nookbook/theme/app_text_styles.dart';
import 'package:nookbook/widgets/empty_state.dart';
import 'package:nookbook/widgets/price_text.dart';

/// Lịch sử đơn hàng theo bố cục thẻ và tiến trình trong thiết kế.
class OrdersPage extends ConsumerWidget {
  const OrdersPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final orders = ref.watch(ordersProvider);
    return Scaffold(
      body: SafeArea(
        child: orders.when(
          loading: () => const Center(child: CircularProgressIndicator()),
          error: (e, _) => ErrorView(
              message: errorMessage(e),
              onRetry: () => ref.invalidate(ordersProvider)),
          data: (list) => list.isEmpty
              ? EmptyState(
                  icon: Icons.receipt_long_outlined,
                  title: 'Chưa có đơn hàng',
                  message: 'Các đơn bạn đặt sẽ xuất hiện tại đây.',
                  buttonLabel: 'Khám phá sách ngay',
                  onButtonPressed: () => context.go(AppRoutes.categoryBooks),
                )
              : ListView(
                  padding: const EdgeInsets.fromLTRB(20, 18, 20, 28),
                  children: [
                    Text(
                      'TÀI KHOẢN CỦA TÔI',
                      style: AppTextStyles.label(
                        color: AppColors.primary,
                        weight: FontWeight.w700,
                      ).copyWith(fontSize: 11, letterSpacing: 1.2),
                    ),
                    const SizedBox(height: 8),
                    Text('Lịch sử đơn hàng',
                        style: AppTextStyles.displayLarge()),
                    const SizedBox(height: 6),
                    Text(
                      'Theo dõi hành trình những cuốn sách đến với bạn.',
                      style: AppTextStyles.bodyMedium(
                        color: AppColors.textSecondary,
                      ),
                    ),
                    const SizedBox(height: 22),
                    for (final order in list) ...[
                      _OrderCard(order: order),
                      const SizedBox(height: 14),
                    ],
                  ],
                ),
        ),
      ),
    );
  }
}

class _OrderCard extends ConsumerStatefulWidget {
  const _OrderCard({required this.order});
  final Order order;

  @override
  ConsumerState<_OrderCard> createState() => _OrderCardState();
}

class _OrderCardState extends ConsumerState<_OrderCard> {
  late bool expanded = false;

  Future<void> _cancelOrder(Order order) async {
    final ok = await showConfirmDialog(
      context,
      icon: Icons.cancel_outlined,
      title: 'Hủy đơn hàng ${orderCode(order.id)}?',
      message:
          'Đơn hàng sẽ bị hủy và số lượng sách sẽ được hoàn lại vào kho.',
      confirmLabel: 'Xác nhận hủy',
      destructive: true,
    );
    if (!ok || !mounted) return;
    try {
      await ref.read(orderRepositoryProvider).cancelOrder(order.id);
      ref.invalidate(ordersProvider);
      ref.invalidate(orderByIdProvider(order.id));
      if (mounted) {
        AppToast.success(
          context,
          title: 'Đã hủy đơn hàng',
          message: 'Đơn hàng ${orderCode(order.id)} đã được hủy thành công.',
        );
      }
    } catch (e) {
      if (mounted) {
        AppToast.error(
          context,
          title: 'Chưa thể hủy',
          message: errorMessage(e),
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final order = widget.order;
    final canCancel = order.status == OrderStatus.processing;
    return InkWell(
      borderRadius: BorderRadius.circular(20),
      onTap: () => setState(() => expanded = !expanded),
      child: Container(
        decoration: BoxDecoration(
            color: Colors.white,
            borderRadius: BorderRadius.circular(20),
            border: Border.all(color: AppColors.border)),
        child: Column(
          children: [
            Padding(
              padding: const EdgeInsets.fromLTRB(16, 16, 12, 14),
              child: Row(
                children: [
                  Container(
                      width: 42,
                      height: 42,
                      decoration: BoxDecoration(
                          color: AppColors.cardTint,
                          borderRadius: BorderRadius.circular(14)),
                      child: const Icon(Icons.inventory_2_outlined,
                          color: AppColors.primary)),
                  const SizedBox(width: 12),
                  Expanded(
                      child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                        Text(orderCode(order.id),
                            style:
                                const TextStyle(fontWeight: FontWeight.w700)),
                        Text(
                            order.orderDate == null
                                ? ''
                                : formatDate(order.orderDate!),
                            style: const TextStyle(
                                color: AppColors.textSecondary, fontSize: 11))
                      ])),
                  _StatusPill(status: order.status),
                ],
              ),
            ),
            Padding(
              padding: const EdgeInsets.fromLTRB(58, 0, 16, 14),
              child: Row(children: [
                PriceText(price: order.total),
                const SizedBox(width: 8),
                Icon(
                    expanded
                        ? Icons.keyboard_arrow_up
                        : Icons.keyboard_arrow_down,
                    size: 20)
              ]),
            ),
            if (expanded) ...[
              const Divider(height: 1),
              if (order.status != OrderStatus.cancelled)
                Padding(
                    padding: const EdgeInsets.fromLTRB(20, 20, 20, 12),
                    child: _OrderProgress(status: order.status))
              else
                const Padding(
                  padding: EdgeInsets.fromLTRB(20, 16, 20, 8),
                  child: Row(
                    children: [
                      Icon(Icons.cancel_outlined,
                          size: 16, color: AppColors.danger),
                      SizedBox(width: 8),
                      Text(
                        'Đơn hàng này đã bị hủy.',
                        style: TextStyle(
                          color: AppColors.danger,
                          fontSize: 12,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ],
                  ),
                ),
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 4, 16, 16),
                child: Row(
                  children: [
                    if (canCancel) ...[
                      Expanded(
                        child: OutlinedButton.icon(
                          style: OutlinedButton.styleFrom(
                            foregroundColor: AppColors.danger,
                            side: const BorderSide(color: AppColors.danger),
                          ),
                          onPressed: () => _cancelOrder(order),
                          icon: const Icon(Icons.cancel_outlined, size: 16),
                          label: const Text('Hủy đơn'),
                        ),
                      ),
                      const SizedBox(width: 10),
                    ],
                    Expanded(
                      child: OutlinedButton.icon(
                        onPressed: () =>
                            context.push('${AppRoutes.orders}/${order.id}'),
                        icon: const Icon(Icons.receipt_long_outlined, size: 16),
                        label: const Text('Xem chi tiết'),
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _StatusPill extends StatelessWidget {
  const _StatusPill({required this.status});
  final OrderStatus status;

  @override
  Widget build(BuildContext context) {
    final delivered = status == OrderStatus.delivered;
    final cancelled = status == OrderStatus.cancelled;
    final bgColor = delivered
        ? AppColors.successSoft
        : cancelled
            ? AppColors.danger.withValues(alpha: 0.12)
            : const Color(0xFFE3EEFC);
    final fgColor = delivered
        ? AppColors.success
        : cancelled
            ? AppColors.danger
            : const Color(0xFF3E76B8);

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
      decoration: BoxDecoration(
          color: bgColor, borderRadius: BorderRadius.circular(20)),
      child: Text(status.label,
          style: TextStyle(
              color: fgColor, fontSize: 10, fontWeight: FontWeight.w700)),
    );
  }
}

class _OrderProgress extends StatelessWidget {
  const _OrderProgress({required this.status});
  final OrderStatus status;

  @override
  Widget build(BuildContext context) {
    final delivered = status == OrderStatus.delivered;
    final shipping = status == OrderStatus.shipping;
    return Row(
      children: [
        const _Step(icon: Icons.check, label: 'Đã xác nhận', active: true),
        _Line(active: shipping || delivered),
        _Step(
            icon: Icons.local_shipping_outlined,
            label: 'Đang vận chuyển',
            active: shipping || delivered),
        _Line(active: delivered),
        _Step(
            icon: Icons.home_outlined,
            label: 'Đã giao hàng',
            active: delivered),
      ],
    );
  }
}

class _Step extends StatelessWidget {
  const _Step({required this.icon, required this.label, required this.active});
  final IconData icon;
  final String label;
  final bool active;

  @override
  Widget build(BuildContext context) => Expanded(
          child: Column(children: [
        Container(
            width: 34,
            height: 34,
            decoration: BoxDecoration(
                color: active ? AppColors.primary : AppColors.cardTint,
                shape: BoxShape.circle),
            child: Icon(icon,
                color: active ? Colors.white : AppColors.textSecondary,
                size: 17)),
        const SizedBox(height: 7),
        Text(label,
            textAlign: TextAlign.center,
            style: const TextStyle(fontSize: 9, color: AppColors.textSecondary))
      ]));
}

class _Line extends StatelessWidget {
  const _Line({required this.active});
  final bool active;

  @override
  Widget build(BuildContext context) => Expanded(
      child: Container(
          height: 2, color: active ? AppColors.primary : AppColors.border));
}
