import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter/material.dart';
import 'package:flutter_facebook_auth/flutter_facebook_auth.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:google_sign_in/google_sign_in.dart';
import 'package:nookbook/core/config/app_config.dart';
import 'package:go_router/go_router.dart';
import 'package:nookbook/core/network/api_error.dart';
import 'package:nookbook/core/router/app_routes.dart';
import 'package:nookbook/theme/app_colors.dart';
import 'package:nookbook/theme/app_text_styles.dart';
import 'package:nookbook/core/utils/formatters.dart';
import 'package:nookbook/core/widgets/confirm_dialog.dart';
import 'package:nookbook/features/account/application/profile_providers.dart';
import 'package:nookbook/features/auth/application/auth_providers.dart';
import 'package:nookbook/features/checkout/presentation/shipping_info_sheet.dart';
import 'package:nookbook/features/favorites/application/favorites_providers.dart';
import 'package:nookbook/features/orders/application/order_providers.dart';
import 'package:nookbook/features/auth/presentation/google_sign_in_button_stub.dart'
    if (dart.library.js_interop) 'package:nookbook/features/auth/presentation/google_sign_in_button_web.dart'
    as google_sign_in_web;

/// Màn 19 "Tài khoản" + màn 24 "Xác nhận đăng xuất".
class AccountPage extends ConsumerWidget {
  const AccountPage({super.key});

  void _soon(BuildContext context, String what) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text('$what sẽ sớm có mặt ở phiên bản sau.')),
    );
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final profile = ref.watch(profileProvider);
    final orders = ref.watch(ordersProvider).valueOrNull;
    final favorites = ref.watch(favoritesProvider);

    Future<void> editInfo() async {
      final saved = await showShippingInfoSheet(context, profile);
      if (saved != null) await ref.read(profileProvider.notifier).update(saved);
    }

    Future<void> changePassword() async {
      final oldPass = TextEditingController();
      final newPass = TextEditingController();
      final repPass = TextEditingController();
      final formKey = GlobalKey<FormState>();
      var changing = false;

      await showDialog(
        context: context,
        builder: (ctx) => StatefulBuilder(
          builder: (ctx, setDialogState) => AlertDialog(
            title: Text(
              profile.hasPassword ? 'Đổi mật khẩu' : 'Thiết lập mật khẩu',
            ),
            content: Form(
              key: formKey,
              child: SingleChildScrollView(
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    if (profile.hasPassword)
                      TextFormField(
                        controller: oldPass,
                        obscureText: true,
                        decoration: const InputDecoration(
                          labelText: 'Mật khẩu hiện tại',
                        ),
                        validator: (v) => (v == null || v.isEmpty)
                            ? 'Nhập mật khẩu hiện tại'
                            : null,
                      ),
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: newPass,
                      obscureText: true,
                      decoration: const InputDecoration(
                        labelText: 'Mật khẩu mới',
                      ),
                      validator: (v) => (v == null || v.length < 6)
                          ? 'Tối thiểu 6 ký tự'
                          : null,
                    ),
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: repPass,
                      obscureText: true,
                      decoration: const InputDecoration(
                        labelText: 'Nhập lại mật khẩu mới',
                      ),
                      validator: (v) => v != newPass.text
                          ? 'Mật khẩu nhập lại không khớp'
                          : null,
                    ),
                  ],
                ),
              ),
            ),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(ctx),
                child: const Text('Hủy'),
              ),
              ElevatedButton(
                onPressed: changing
                    ? null
                    : () async {
                        if (!formKey.currentState!.validate()) return;
                        setDialogState(() => changing = true);
                        try {
                          if (profile.hasPassword) {
                            await ref
                                .read(profileProvider.notifier)
                                .changePassword(
                                  oldPassword: oldPass.text,
                                  newPassword: newPass.text,
                                  repeatNewPassword: repPass.text,
                                );
                          } else {
                            await ref
                                .read(profileProvider.notifier)
                                .setPassword(
                                  password: newPass.text,
                                  repeatPassword: repPass.text,
                                );
                          }
                          if (ctx.mounted) {
                            Navigator.pop(ctx);
                            ScaffoldMessenger.of(context).showSnackBar(
                              const SnackBar(
                                content: Text('Đổi mật khẩu thành công!'),
                              ),
                            );
                          }
                        } catch (e) {
                          if (ctx.mounted) {
                            ScaffoldMessenger.of(ctx).showSnackBar(
                              SnackBar(content: Text(errorMessage(e))),
                            );
                          }
                        } finally {
                          if (ctx.mounted)
                            setDialogState(() => changing = false);
                        }
                      },
                child: changing
                    ? const SizedBox(
                        width: 16,
                        height: 16,
                        child: CircularProgressIndicator(
                          strokeWidth: 2,
                          color: Colors.white,
                        ),
                      )
                    : const Text('Cập nhật'),
              ),
            ],
          ),
        ),
      );
    }

    Future<void> linkGoogle() async {
      try {
        if (AppConfig.useMock) {
          await ref
              .read(profileProvider.notifier)
              .linkGoogleIdToken('mock-google-id-token');
        } else if (kIsWeb) {
          final code =
              await google_sign_in_web.requestGoogleAuthorizationCode();
          if (code == null || code.isEmpty) {
            throw Exception('Không nhận được mã xác thực Google.');
          }
          await ref
              .read(profileProvider.notifier)
              .linkGoogleAuthorizationCode(code);
        } else {
          final account = await GoogleSignIn(
            clientId:
                '39646481924-e5d2d9oqepclfjlejtte8iptpg31qmqv.apps.googleusercontent.com',
            scopes: ['openid', 'email', 'profile'],
          ).signIn();
          if (account == null) return;
          final idToken = (await account.authentication).idToken;
          if (idToken == null || idToken.isEmpty) {
            throw Exception('Không nhận được ID token từ Google.');
          }
          await ref.read(profileProvider.notifier).linkGoogleIdToken(idToken);
        }
        if (context.mounted) {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(content: Text('Đã liên kết Google với tài khoản.')),
          );
        }
      } catch (e) {
        if (context.mounted) {
          ScaffoldMessenger.of(
            context,
          ).showSnackBar(SnackBar(content: Text(errorMessage(e))));
        }
      }
    }

    Future<void> linkFacebook() async {
      try {
        if (AppConfig.useMock) {
          await ref
              .read(profileProvider.notifier)
              .linkFacebook('mock-facebook-token');
        } else {
          if (kIsWeb && !AppConfig.hasFacebookAppId) {
            throw const AppException(
              'Facebook App ID chưa được cấu hình. Hãy chạy lại Flutter với '
              '--dart-define=FACEBOOK_APP_ID=<App ID số>.',
            );
          }
          final result = await FacebookAuth.instance.login(
            permissions: ['email', 'public_profile'],
          );
          if (result.status == LoginStatus.cancelled) {
            return;
          }
          if (result.status != LoginStatus.success) {
            throw Exception(result.message ?? 'Không thể liên kết Facebook.');
          }
          final token = result.accessToken?.tokenString;
          if (token == null || token.isEmpty) {
            throw Exception('Không nhận được access token từ Facebook.');
          }
          await ref.read(profileProvider.notifier).linkFacebook(token);
        }
        if (context.mounted) {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(
              content: Text('Đã liên kết Facebook với tài khoản.'),
            ),
          );
        }
      } catch (e) {
        if (context.mounted) {
          ScaffoldMessenger.of(
            context,
          ).showSnackBar(SnackBar(content: Text(errorMessage(e))));
        }
      }
    }

    return Scaffold(
      appBar: AppBar(title: const Text('Tài khoản')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(20, 4, 20, 24),
        children: [
          _Group(
            children: [
              Padding(
                padding: const EdgeInsets.all(16),
                child: Row(
                  children: [
                    Container(
                      width: 56,
                      height: 56,
                      alignment: Alignment.center,
                      decoration: const BoxDecoration(
                        color: AppColors.primarySoft,
                        shape: BoxShape.circle,
                      ),
                      child: Text(
                        initials(profile.displayName),
                        style: const TextStyle(
                          color: AppColors.primary,
                          fontSize: 18,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ),
                    const SizedBox(width: 14),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            profile.displayName,
                            style: AppTextStyles.titleSerif(),
                          ),
                          if (profile.email.isNotEmpty)
                            Text(
                              profile.email,
                              style: AppTextStyles.bodySmall(),
                            ),
                          const SizedBox(height: 2),
                          Text(
                            'Thành viên yêu sách',
                            style: AppTextStyles.bodySmall(
                              color: AppColors.primary,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: 16),
          _Group(
            children: [
              _Item(
                icon: Icons.inventory_2_outlined,
                label: 'Đơn hàng của tôi',
                trailing: orders == null ? null : '${orders.length}',
                onTap: () => context.push(AppRoutes.orders),
              ),
              _Item(
                icon: Icons.favorite_border,
                label: 'Sách yêu thích',
                trailing: '${favorites.length}',
                onTap: () => context.push(AppRoutes.favorites),
              ),
              _Item(
                icon: Icons.location_on_outlined,
                label: 'Địa chỉ nhận hàng',
                onTap: editInfo,
              ),
            ],
          ),
          const SizedBox(height: 16),
          _Group(
            children: [
              _Item(
                icon: Icons.person_outline,
                label: 'Thông tin cá nhân',
                onTap: editInfo,
              ),
              _Item(
                icon: Icons.lock_outline,
                label:
                    profile.hasPassword ? 'Đổi mật khẩu' : 'Thiết lập mật khẩu',
                trailing: profile.hasPassword ? 'Đã thiết lập' : null,
                onTap: changePassword,
              ),
              _Item(
                icon: Icons.g_mobiledata,
                label: 'Google',
                trailing: profile.linkedProviders.contains('GOOGLE')
                    ? 'Đã liên kết'
                    : 'Liên kết',
                onTap: profile.linkedProviders.contains('GOOGLE')
                    ? () => ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(
                            content: Text('Google đã được liên kết.'),
                          ),
                        )
                    : linkGoogle,
              ),
              _Item(
                icon: Icons.facebook,
                label: 'Facebook',
                trailing: profile.linkedProviders.contains('FACEBOOK')
                    ? 'Đã liên kết'
                    : 'Liên kết',
                onTap: profile.linkedProviders.contains('FACEBOOK')
                    ? () => ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(
                            content: Text('Facebook đã được liên kết.'),
                          ),
                        )
                    : linkFacebook,
              ),
              _Item(
                icon: Icons.notifications_none,
                label: 'Thông báo',
                onTap: () => context.push(AppRoutes.notifications),
              ),
              _Item(
                icon: Icons.help_outline,
                label: 'Trợ giúp & liên hệ',
                onTap: () => _soon(context, 'Trợ giúp & liên hệ'),
              ),
              _Item(
                icon: Icons.shield_outlined,
                label: 'Chính sách bảo mật',
                onTap: () => _soon(context, 'Chính sách bảo mật'),
              ),
            ],
          ),
          const SizedBox(height: 16),
          InkWell(
            borderRadius: BorderRadius.circular(16),
            onTap: () async {
              final ok = await showConfirmDialog(
                context,
                icon: Icons.logout,
                title: 'Bạn muốn đăng xuất?',
                message:
                    'Danh sách yêu thích và đơn hàng của bạn vẫn được lưu. Hẹn gặp bạn ở những trang sách tiếp theo.',
                confirmLabel: 'Đăng xuất',
                destructive: false,
              );
              if (ok) await ref.read(authProvider.notifier).logout();
            },
            child: const Padding(
              padding: EdgeInsets.all(12),
              child: Row(
                children: [
                  Icon(Icons.logout, color: AppColors.primary),
                  SizedBox(width: 12),
                  Expanded(
                    child: Text(
                      'Đăng xuất',
                      style: TextStyle(color: AppColors.primary),
                    ),
                  ),
                  Icon(Icons.chevron_right, color: AppColors.textSecondary),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _Group extends StatelessWidget {
  const _Group({required this.children});

  final List<Widget> children;

  @override
  Widget build(BuildContext context) => Container(
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(20),
          border: Border.all(color: AppColors.border),
        ),
        child: Column(children: children),
      );
}

class _Item extends StatelessWidget {
  const _Item({
    required this.icon,
    required this.label,
    required this.onTap,
    this.trailing,
  });

  final IconData icon;
  final String label;
  final String? trailing;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) => ListTile(
        leading: Icon(icon, color: AppColors.textPrimary),
        title: Text(label),
        trailing: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            if (trailing != null)
              Text(
                trailing!,
                style: const TextStyle(color: AppColors.textSecondary),
              ),
            const Icon(Icons.chevron_right, color: AppColors.textSecondary),
          ],
        ),
        onTap: onTap,
      );
}
