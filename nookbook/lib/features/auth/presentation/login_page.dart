import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_facebook_auth/flutter_facebook_auth.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:google_sign_in/google_sign_in.dart';
import 'package:nookbook/core/config/app_config.dart';
import 'package:nookbook/core/network/api_error.dart';
import 'package:nookbook/core/router/app_routes.dart';
import 'package:nookbook/theme/app_colors.dart';
import 'package:nookbook/theme/app_text_styles.dart';
import 'package:nookbook/widgets/outlined_action_button.dart';
import 'package:nookbook/widgets/primary_button.dart';
import 'package:nookbook/features/auth/application/auth_providers.dart';
import 'google_sign_in_button_stub.dart'
    if (dart.library.js_interop) 'google_sign_in_button_web.dart'
    as google_sign_in_web;

/// Màn 20 "Đăng nhập người dùng" và màn 21 "Đăng nhập quản trị viên" (chuyển bằng tab).
class LoginPage extends ConsumerStatefulWidget {
  const LoginPage({super.key});

  @override
  ConsumerState<LoginPage> createState() => _LoginPageState();
}

class _LoginPageState extends ConsumerState<LoginPage> {
  final _formKey = GlobalKey<FormState>();
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _loading = false;
  bool _obscure = true;
  bool _admin = false;
  String? _error;
  late final GoogleSignIn _googleSignIn;

  @override
  void initState() {
    super.initState();
    _googleSignIn = GoogleSignIn(
      clientId:
          '39646481924-e5d2d9oqepclfjlejtte8iptpg31qmqv.apps.googleusercontent.com',
      scopes: ['openid', 'email', 'profile'],
    );
  }

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  void _navigateAfterLogin() {
    if (!mounted) return;
    final auth = ref.read(authProvider);
    if (auth.isAdmin) {
      ref.read(redirectPathProvider.notifier).state = null;
      context.go(AppRoutes.adminDashboard);
      return;
    }
    final redirect = ref.read(redirectPathProvider);
    if (redirect != null && redirect.isNotEmpty) {
      ref.read(redirectPathProvider.notifier).state = null;
      context.go(redirect);
    } else {
      context.go(_admin ? AppRoutes.adminDashboard : AppRoutes.home);
    }
  }

  Future<void> _submit() async {
    if (!_formKey.currentState!.validate()) return;
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      await ref
          .read(authProvider.notifier)
          .login(_email.text.trim(), _password.text, asAdmin: _admin);
      _navigateAfterLogin();
    } catch (e) {
      if (mounted) setState(() => _error = errorMessage(e));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _loginWithGoogle() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      if (AppConfig.useMock) {
        await ref
            .read(authProvider.notifier)
            .loginWithGoogle('mock-google-id-token');
        _navigateAfterLogin();
        return;
      }
      if (kIsWeb) {
        final code = await google_sign_in_web.requestGoogleAuthorizationCode();
        if (code == null || code.isEmpty) {
          throw const AppException('Không nhận được mã đăng nhập Google.');
        }
        await ref
            .read(authProvider.notifier)
            .loginWithGoogleAuthorizationCode(code);
        _navigateAfterLogin();
        return;
      }
      final account = await _googleSignIn.signIn();
      if (account == null) {
        return; // User cancelled
      }
      await _loginWithGoogleAccount(account);
    } catch (e) {
      if (mounted) setState(() => _error = errorMessage(e));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _loginWithGoogleAccount(GoogleSignInAccount account) async {
    if (!mounted) return;
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final idToken = (await account.authentication).idToken;
      if (idToken == null || idToken.isEmpty) {
        throw const AppException('Không nhận được ID token từ Google.');
      }
      await ref.read(authProvider.notifier).loginWithGoogle(idToken);
      _navigateAfterLogin();
    } catch (e) {
      if (mounted) setState(() => _error = errorMessage(e));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _loginWithFacebook() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      if (AppConfig.useMock) {
        await ref
            .read(authProvider.notifier)
            .loginWithFacebook('mock-facebook-access-token');
        _navigateAfterLogin();
        return;
      }
      if (kIsWeb && !AppConfig.hasFacebookAppId) {
        throw const AppException(
          'Facebook App ID chưa được cấu hình. Hãy chạy lại Flutter với '
          '--dart-define=FACEBOOK_APP_ID=<App ID số>.',
        );
      }
      late final LoginResult result;
      try {
        result = await FacebookAuth.instance.login(
          permissions: ['email', 'public_profile'],
        );
      } catch (e) {
        throw AppException('Lỗi Facebook SDK: $e');
      }
      if (result.status == LoginStatus.cancelled) {
        return;
      }
      if (result.status != LoginStatus.success) {
        throw AppException(
          result.message ?? 'Đăng nhập Facebook không thành công.',
        );
      }
      final token = result.accessToken?.tokenString;
      if (token == null || token.isEmpty) {
        throw const AppException('Không nhận được access token từ Facebook.');
      }
      await ref.read(authProvider.notifier).loginWithFacebook(token);
      _navigateAfterLogin();
    } catch (e) {
      if (mounted) setState(() => _error = errorMessage(e));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _showForgotPasswordDialog() async {
    final emailCtrl = TextEditingController(text: _email.text.trim());
    final formKey = GlobalKey<FormState>();
    var sending = false;
    await showDialog(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDialogState) => AlertDialog(
          title: const Text('Quên mật khẩu'),
          content: Form(
            key: formKey,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'Nhập email của bạn để nhận mã đặt lại mật khẩu.',
                  style:
                      TextStyle(color: AppColors.textSecondary, fontSize: 13),
                ),
                const SizedBox(height: 16),
                TextFormField(
                  controller: emailCtrl,
                  keyboardType: TextInputType.emailAddress,
                  decoration: const InputDecoration(hintText: 'ban@email.com'),
                  validator: (v) => (v == null || !v.contains('@'))
                      ? 'Nhập email hợp lệ'
                      : null,
                ),
              ],
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx),
              child: const Text('Hủy'),
            ),
            ElevatedButton(
              onPressed: sending
                  ? null
                  : () async {
                      if (!formKey.currentState!.validate()) return;
                      setDialogState(() => sending = true);
                      try {
                        await ref
                            .read(authRepositoryProvider)
                            .forgotPassword(email: emailCtrl.text.trim());
                        if (ctx.mounted && mounted) {
                          Navigator.pop(ctx);
                          ScaffoldMessenger.of(context).showSnackBar(
                            const SnackBar(
                              content: Text(
                                AppConfig.useMock
                                    ? 'Bản thử nghiệm dùng mã xác nhận 123456.'
                                    : 'Đã gửi mã xác nhận 6 số đến email của bạn.',
                              ),
                            ),
                          );
                          _showResetPasswordDialog(
                            email: emailCtrl.text.trim(),
                          );
                        }
                      } catch (e) {
                        if (ctx.mounted) {
                          ScaffoldMessenger.of(ctx).showSnackBar(
                            SnackBar(content: Text(errorMessage(e))),
                          );
                        }
                      } finally {
                        if (ctx.mounted) setDialogState(() => sending = false);
                      }
                    },
              child: sending
                  ? const SizedBox(
                      width: 16,
                      height: 16,
                      child: CircularProgressIndicator(
                          strokeWidth: 2, color: Colors.white),
                    )
                  : const Text('Gửi yêu cầu'),
            ),
          ],
        ),
      ),
    );
  }

  Future<void> _showResetPasswordDialog({required String email}) async {
    final tokenCtrl = TextEditingController();
    final newPassCtrl = TextEditingController();
    final repeatPassCtrl = TextEditingController();
    final formKey = GlobalKey<FormState>();
    var resetting = false;
    var codeVerified = false;
    var obscureNewPassword = true;
    var obscureRepeatPassword = true;
    await showDialog(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDialogState) => AlertDialog(
          title: const Text('Đặt lại mật khẩu'),
          content: Form(
            key: formKey,
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Nhập mã 6 số trong email để tiếp tục.',
                    style:
                        TextStyle(color: AppColors.textSecondary, fontSize: 13),
                  ),
                  const SizedBox(height: 14),
                  TextFormField(
                    controller: tokenCtrl,
                    keyboardType: TextInputType.number,
                    maxLength: 6,
                    inputFormatters: [
                      FilteringTextInputFormatter.digitsOnly,
                    ],
                    readOnly: codeVerified,
                    decoration: const InputDecoration(
                      hintText: 'Mã xác nhận gồm 6 số',
                      counterText: '',
                    ),
                    validator: (v) =>
                        v == null || !RegExp(r'^\d{6}$').hasMatch(v.trim())
                            ? 'Mã xác nhận phải gồm đúng 6 số'
                            : null,
                  ),
                  if (codeVerified) ...[
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: newPassCtrl,
                      obscureText: obscureNewPassword,
                      decoration: InputDecoration(
                        hintText: 'Mật khẩu mới (ít nhất 6 ký tự)',
                        suffixIcon: IconButton(
                          tooltip: obscureNewPassword
                              ? 'Hiện mật khẩu'
                              : 'Ẩn mật khẩu',
                          icon: Icon(
                            obscureNewPassword
                                ? Icons.visibility_off_outlined
                                : Icons.visibility_outlined,
                          ),
                          onPressed: () => setDialogState(
                            () => obscureNewPassword = !obscureNewPassword,
                          ),
                        ),
                      ),
                      validator: (v) => (v == null || v.length < 6)
                          ? 'Tối thiểu 6 ký tự'
                          : null,
                    ),
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: repeatPassCtrl,
                      obscureText: obscureRepeatPassword,
                      decoration: InputDecoration(
                        hintText: 'Nhập lại mật khẩu mới',
                        suffixIcon: IconButton(
                          tooltip: obscureRepeatPassword
                              ? 'Hiện mật khẩu'
                              : 'Ẩn mật khẩu',
                          icon: Icon(
                            obscureRepeatPassword
                                ? Icons.visibility_off_outlined
                                : Icons.visibility_outlined,
                          ),
                          onPressed: () => setDialogState(
                            () =>
                                obscureRepeatPassword = !obscureRepeatPassword,
                          ),
                        ),
                      ),
                      validator: (v) => v != newPassCtrl.text
                          ? 'Mật khẩu xác nhận không khớp'
                          : null,
                    ),
                  ],
                ],
              ),
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx),
              child: const Text('Đóng'),
            ),
            ElevatedButton(
              onPressed: resetting
                  ? null
                  : () async {
                      if (!formKey.currentState!.validate()) return;
                      setDialogState(() => resetting = true);
                      try {
                        final repository = ref.read(authRepositoryProvider);
                        if (!codeVerified) {
                          await repository.verifyPasswordResetCode(
                            email: email,
                            code: tokenCtrl.text.trim(),
                          );
                          if (ctx.mounted) {
                            setDialogState(() => codeVerified = true);
                          }
                        } else {
                          await repository.resetPassword(
                            token: tokenCtrl.text.trim(),
                            newPassword: newPassCtrl.text,
                            repeatNewPassword: repeatPassCtrl.text,
                          );
                          if (ctx.mounted && mounted) {
                            Navigator.pop(ctx);
                            ScaffoldMessenger.of(context).showSnackBar(
                              const SnackBar(
                                content: Text(
                                    'Đặt lại mật khẩu thành công! Vui lòng đăng nhập.'),
                              ),
                            );
                          }
                        }
                      } catch (e) {
                        if (ctx.mounted) {
                          ScaffoldMessenger.of(ctx).showSnackBar(
                            SnackBar(content: Text(errorMessage(e))),
                          );
                        }
                      } finally {
                        if (ctx.mounted) {
                          setDialogState(() => resetting = false);
                        }
                      }
                    },
              child: resetting
                  ? const SizedBox(
                      width: 16,
                      height: 16,
                      child: CircularProgressIndicator(
                        strokeWidth: 2,
                        color: Colors.white,
                      ),
                    )
                  : Text(codeVerified ? 'Đổi mật khẩu' : 'Xác nhận mã'),
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: Form(
                key: _formKey,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Text('NookBook', style: AppTextStyles.displayMedium()),
                    const SizedBox(height: 12),
                    Align(
                      alignment: Alignment.centerLeft,
                      child: TextButton.icon(
                        onPressed: () => context.go(AppRoutes.home),
                        icon: const Icon(Icons.arrow_back, size: 16),
                        label: const Text('Trở về'),
                        style: TextButton.styleFrom(
                          foregroundColor: AppColors.textSecondary,
                          padding: EdgeInsets.zero,
                        ),
                      ),
                    ),
                    _RoleTabs(
                      admin: _admin,
                      onChanged: (v) => setState(() {
                        _admin = v;
                        _error = null;
                      }),
                    ),
                    const SizedBox(height: 20),
                    Text(
                      _admin ? 'KHÔNG GIAN QUẢN TRỊ' : 'CHÀO MỪNG ĐẾN NOOKBOOK',
                      style: const TextStyle(
                        color: AppColors.primary,
                        fontSize: 11,
                        fontWeight: FontWeight.w700,
                        letterSpacing: 1.2,
                      ),
                    ),
                    const SizedBox(height: 8),
                    Text(
                      _admin
                          ? 'Đăng nhập quản trị'
                          : 'Thật vui khi gặp lại bạn.',
                      style: AppTextStyles.displayMedium(),
                    ),
                    const SizedBox(height: 8),
                    Text(
                      _admin
                          ? 'Chỉ dành cho nhân sự được cấp quyền.'
                          : 'Đăng nhập để tiếp tục hành trình đọc của bạn.',
                      style: AppTextStyles.bodyMedium(
                        color: AppColors.textSecondary,
                      ),
                    ),
                    const SizedBox(height: 24),
                    const _Label('Email'),
                    TextFormField(
                      controller: _email,
                      keyboardType: TextInputType.emailAddress,
                      decoration: InputDecoration(
                        hintText:
                            _admin ? 'admin@nookbook.vn' : 'ban@email.com',
                      ),
                      validator: (v) => (v == null || !v.contains('@'))
                          ? 'Nhập email hợp lệ'
                          : null,
                    ),
                    const SizedBox(height: 16),
                    const _Label('Mật khẩu'),
                    TextFormField(
                      controller: _password,
                      obscureText: _obscure,
                      decoration: InputDecoration(
                        hintText: 'Nhập mật khẩu của bạn',
                        suffixIcon: IconButton(
                          onPressed: () => setState(() => _obscure = !_obscure),
                          icon: Icon(_obscure
                              ? Icons.visibility_off_outlined
                              : Icons.visibility_outlined),
                        ),
                      ),
                      validator: (v) =>
                          (v == null || v.isEmpty) ? 'Nhập mật khẩu' : null,
                    ),
                    Align(
                      alignment: Alignment.centerLeft,
                      child: TextButton(
                        onPressed: _showForgotPasswordDialog,
                        style: TextButton.styleFrom(padding: EdgeInsets.zero),
                        child: const Text('Quên mật khẩu?'),
                      ),
                    ),
                    if (_error != null) ...[
                      Container(
                        padding: const EdgeInsets.all(12),
                        decoration: BoxDecoration(
                          color: AppColors.dangerSoft,
                          borderRadius: BorderRadius.circular(12),
                        ),
                        child: Text(_error!,
                            style: const TextStyle(color: AppColors.danger)),
                      ),
                      const SizedBox(height: 12),
                    ],
                    PrimaryButton(
                      label: _admin ? 'Đăng nhập quản trị' : 'Đăng nhập',
                      loading: _loading,
                      onPressed: _submit,
                    ),
                    const SizedBox(height: 20),
                    if (_admin)
                      Container(
                        padding: const EdgeInsets.all(16),
                        decoration: BoxDecoration(
                          color: Colors.white,
                          borderRadius: BorderRadius.circular(16),
                          border: Border.all(color: AppColors.border),
                        ),
                        child: Text(
                          'Tài khoản quản trị được cấp bởi NookBook. Liên hệ người phụ trách nếu bạn cần quyền truy cập.',
                          style: AppTextStyles.bodySmall(),
                        ),
                      )
                    else ...[
                      Center(
                        child: Text('hoặc tiếp tục với',
                            style: AppTextStyles.bodySmall()),
                      ),
                      const SizedBox(height: 12),
                      Row(
                        children: [
                          Expanded(
                            child: OutlinedActionButton(
                              label: 'Google',
                              leading: const _GoogleBrandMark(),
                              onPressed: _loading ? null : _loginWithGoogle,
                            ),
                          ),
                          const SizedBox(width: 12),
                          Expanded(
                            child: OutlinedActionButton(
                              label: 'Facebook',
                              leading: const Icon(
                                Icons.facebook,
                                size: 20,
                                color: Color(0xFF1877F2),
                              ),
                              onPressed: _loading ? null : _loginWithFacebook,
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 16),
                      Center(
                        child: Wrap(
                          crossAxisAlignment: WrapCrossAlignment.center,
                          children: [
                            const Text('Chưa có tài khoản? ',
                                style: TextStyle(fontSize: 13)),
                            GestureDetector(
                              onTap: () => context.go(AppRoutes.register),
                              child: const Text(
                                'Đăng ký ngay',
                                style: TextStyle(
                                  fontSize: 13,
                                  color: AppColors.primary,
                                  fontWeight: FontWeight.w700,
                                ),
                              ),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _GoogleBrandMark extends StatelessWidget {
  const _GoogleBrandMark();

  @override
  Widget build(BuildContext context) {
    return ShaderMask(
      blendMode: BlendMode.srcIn,
      shaderCallback: (bounds) => const LinearGradient(
        colors: [
          Color(0xFF4285F4),
          Color(0xFF34A853),
          Color(0xFFFBBC05),
          Color(0xFFEA4335),
        ],
      ).createShader(bounds),
      child: const Text(
        'G',
        style: TextStyle(
          color: Colors.white,
          fontSize: 20,
          fontWeight: FontWeight.w700,
          height: 1,
        ),
      ),
    );
  }
}

class _Label extends StatelessWidget {
  const _Label(this.text);

  final String text;

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.only(bottom: 8),
        child: Text(text,
            style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13)),
      );
}

class _RoleTabs extends StatelessWidget {
  const _RoleTabs({required this.admin, required this.onChanged});

  final bool admin;
  final ValueChanged<bool> onChanged;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(4),
      decoration: BoxDecoration(
        color: AppColors.cardTint,
        borderRadius: BorderRadius.circular(16),
      ),
      child: Row(
        children: [
          Expanded(
            child: _Tab(
              label: 'Người dùng',
              selected: !admin,
              onTap: () => onChanged(false),
            ),
          ),
          Expanded(
            child: _Tab(
              label: 'Quản trị viên',
              selected: admin,
              onTap: () => onChanged(true),
            ),
          ),
        ],
      ),
    );
  }
}

class _Tab extends StatelessWidget {
  const _Tab({
    required this.label,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      borderRadius: BorderRadius.circular(12),
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 10),
        alignment: Alignment.center,
        decoration: BoxDecoration(
          color: selected ? Colors.white : Colors.transparent,
          borderRadius: BorderRadius.circular(12),
          boxShadow: selected
              ? [
                  BoxShadow(
                    color: Colors.black.withValues(alpha: 0.04),
                    blurRadius: 8,
                    offset: const Offset(0, 2),
                  ),
                ]
              : null,
        ),
        child: Text(
          label,
          style: TextStyle(
            fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
            color: selected ? AppColors.textPrimary : AppColors.textSecondary,
          ),
        ),
      ),
    );
  }
}
