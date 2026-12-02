import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:nookbook/core/widgets/confirm_dialog.dart';
import 'package:nookbook/features/auth/application/auth_providers.dart';
import 'package:nookbook/theme/app_colors.dart';

/// Khung 4 tab của quản trị viên: Tổng quan / Sách / Danh mục / Đơn hàng.
class AdminShell extends StatelessWidget {
  const AdminShell({super.key, required this.navigationShell});

  final StatefulNavigationShell navigationShell;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: navigationShell,
      bottomNavigationBar: SafeArea(
        top: false,
        child: Container(
          height: 72,
          decoration: const BoxDecoration(
            color: Colors.white,
            border: Border(top: BorderSide(color: AppColors.border)),
          ),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceAround,
            children: [
              _AdminNavItem(
                icon: Icons.grid_view_outlined,
                activeIcon: Icons.grid_view,
                label: 'Tổng quan',
                selected: navigationShell.currentIndex == 0,
                onTap: () => _go(navigationShell, 0),
              ),
              _AdminNavItem(
                icon: Icons.menu_book_outlined,
                activeIcon: Icons.menu_book,
                label: 'Sách',
                selected: navigationShell.currentIndex == 1,
                onTap: () => _go(navigationShell, 1),
              ),
              _AdminNavItem(
                icon: Icons.layers_outlined,
                activeIcon: Icons.layers,
                label: 'Danh mục',
                selected: navigationShell.currentIndex == 2,
                onTap: () => _go(navigationShell, 2),
              ),
              _AdminNavItem(
                icon: Icons.inventory_2_outlined,
                activeIcon: Icons.inventory_2,
                label: 'Đơn hàng',
                selected: navigationShell.currentIndex == 3,
                onTap: () => _go(navigationShell, 3),
              ),
            ],
          ),
        ),
      ),
    );
  }

  void _go(StatefulNavigationShell navigationShell, int index) {
    navigationShell.goBranch(
      index,
      initialLocation: index == navigationShell.currentIndex,
    );
  }
}

class _AdminNavItem extends StatelessWidget {
  const _AdminNavItem({
    required this.icon,
    required this.activeIcon,
    required this.label,
    required this.selected,
    required this.onTap,
  });

  final IconData icon;
  final IconData activeIcon;
  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) => InkWell(
        onTap: onTap,
        child: SizedBox(
          width: 82,
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Icon(
                selected ? activeIcon : icon,
                color: selected ? AppColors.primary : AppColors.textSecondary,
                size: 22,
              ),
              const SizedBox(height: 4),
              Text(
                label,
                style: TextStyle(
                  fontSize: 10,
                  fontWeight: selected ? FontWeight.w700 : FontWeight.w400,
                  color: selected ? AppColors.primary : AppColors.textSecondary,
                ),
              ),
            ],
          ),
        ),
      );
}

/// Nút đăng xuất ở góc phải thanh tiêu đề của các màn quản trị.
class AdminLogoutButton extends ConsumerWidget {
  const AdminLogoutButton({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return IconButton(
      tooltip: 'Đăng xuất',
      icon: const Icon(Icons.logout),
      color: Theme.of(context).colorScheme.primary,
      onPressed: () async {
        final ok = await showConfirmDialog(
          context,
          icon: Icons.logout,
          title: 'Bạn muốn đăng xuất?',
          message: 'Phiên quản trị sẽ kết thúc trên thiết bị này.',
          confirmLabel: 'Đăng xuất',
          destructive: false,
        );
        if (ok) await ref.read(authProvider.notifier).logout();
      },
    );
  }
}
