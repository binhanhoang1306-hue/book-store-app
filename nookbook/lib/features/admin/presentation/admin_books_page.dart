import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:nookbook/core/network/api_error.dart';
import 'package:nookbook/core/router/app_routes.dart';
import 'package:nookbook/theme/app_colors.dart';
import 'package:nookbook/theme/app_text_styles.dart';
import 'package:nookbook/widgets/price_text.dart';
import 'package:nookbook/core/widgets/app_search_bar.dart';
import 'package:nookbook/core/widgets/app_toast.dart';
import 'package:nookbook/core/widgets/confirm_dialog.dart';
import 'package:nookbook/core/widgets/error_view.dart';
import 'package:nookbook/features/admin/presentation/admin_shell.dart';
import 'package:nookbook/features/books/application/book_providers.dart';
import 'package:nookbook/features/books/domain/book.dart';
import 'package:nookbook/features/books/domain/category_import_result.dart';
import 'package:nookbook/features/books/presentation/widgets/book_cover.dart';

/// Màn 31 "Quản lý sách", 32 "Tìm kiếm sách", 35 "Xác nhận xóa sách".
class AdminBooksPage extends ConsumerStatefulWidget {
  const AdminBooksPage({super.key});

  @override
  ConsumerState<AdminBooksPage> createState() => _AdminBooksPageState();
}

class _AdminBooksPageState extends ConsumerState<AdminBooksPage> {
  final _search = TextEditingController();
  String _query = '';
  bool _isImporting = false;
  String? _importProgress;

  @override
  void dispose() {
    _search.dispose();
    super.dispose();
  }

  Future<void> _delete(Book b) async {
    final ok = await showConfirmDialog(
      context,
      icon: Icons.delete_outline,
      title: 'Xóa đầu sách này?',
      message:
          '"${b.title}" sẽ bị gỡ khỏi cửa hàng. Các đơn hàng đã đặt vẫn được giữ nguyên. Thao tác này không thể hoàn tác.',
      confirmLabel: 'Xóa sách',
    );
    if (!ok || !mounted) return;
    try {
      await ref.read(bookRepositoryProvider).deleteBook(b.id);
      refreshCatalog(ref);
      if (mounted) AppToast.success(context, title: 'Đã xóa "${b.title}"');
    } catch (e) {
      if (mounted) {
        AppToast.error(context,
            title: 'Chưa thể xóa sách', message: errorMessage(e));
      }
    }
  }

  Future<void> _importCatalog() async {
    if (_isImporting) return;
    final confirmed = await showConfirmDialog(
      context,
      icon: Icons.cloud_download_outlined,
      title: 'Bổ sung sách cho tất cả thể loại?',
      message:
          'Sẽ tìm sách từ Google Books và bổ sung mỗi thể loại lên tối đa 200 cuốn.',
      confirmLabel: 'Bắt đầu nhập',
    );
    if (!confirmed || !mounted) return;
    setState(() {
      _isImporting = true;
      _importProgress = 'Đang chuẩn bị...';
    });

    final results = <CategoryImportResult>[];
    try {
      final categories = await ref.read(categoriesProvider.future);
      for (var index = 0; index < categories.length; index++) {
        if (!mounted) return;
        final category = categories[index];
        setState(() {
          _importProgress =
              'Thể loại ${index + 1}/${categories.length}: ${category.name}';
        });
        results.add(await ref.read(bookRepositoryProvider).importCategoryBooks(
              category.id,
              targetCount: 200,
            ));
      }

      if (!mounted) return;
      refreshCatalog(ref);
      final addedCount = results.fold<int>(
        0,
        (total, result) => total + result.addedCount,
      );
      final incomplete = results
          .where((result) => result.totalCount < 200)
          .map((result) => result.categoryName)
          .toList();
      AppToast.success(
        context,
        title: 'Đã hoàn tất nhập sách',
        message: incomplete.isEmpty
            ? 'Đã thêm $addedCount sách; mỗi thể loại hiện có ít nhất 200 cuốn.'
            : 'Đã thêm $addedCount sách. Chưa đủ 200 cuốn: ${incomplete.join(', ')}.',
      );
    } catch (e) {
      if (!mounted) return;
      refreshCatalog(ref);
      final addedCount = results.fold<int>(
        0,
        (total, result) => total + result.addedCount,
      );
      AppToast.error(
        context,
        title: 'Nhập sách chưa hoàn tất',
        message: 'Đã thêm $addedCount sách trước khi dừng. ${errorMessage(e)}',
      );
    } finally {
      if (mounted) {
        setState(() {
          _isImporting = false;
          _importProgress = null;
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final books = ref.watch(booksProvider);
    return Scaffold(
      appBar: AppBar(
        title: const Text('Quản lý sách'),
        actions: const [AdminLogoutButton()],
      ),
      body: books.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => ErrorView(
          message: errorMessage(e),
          onRetry: () => ref.invalidate(booksProvider),
        ),
        data: (all) {
          final q = _query.toLowerCase();
          final list = q.isEmpty
              ? all
              : all
                  .where((b) =>
                      b.title.toLowerCase().contains(q) ||
                      b.author.toLowerCase().contains(q) ||
                      (b.isbn ?? '').toLowerCase().contains(q))
                  .toList();
          return ListView(
            padding: const EdgeInsets.fromLTRB(20, 0, 20, 24),
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    q.isEmpty
                        ? '${all.length} đầu sách'
                        : '${list.length} kết quả phù hợp',
                    style: AppTextStyles.bodySmall(),
                  ),
                  TextButton.icon(
                    onPressed: () => context.push(AppRoutes.adminBookNew),
                    icon: const Icon(Icons.add, size: 18),
                    label: const Text('Thêm sách'),
                  ),
                ],
              ),
              SizedBox(
                width: double.infinity,
                child: OutlinedButton.icon(
                  onPressed: _isImporting ? null : _importCatalog,
                  icon: _isImporting
                      ? const SizedBox(
                          width: 16,
                          height: 16,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        )
                      : const Icon(Icons.cloud_download_outlined),
                  label: Text(
                    _isImporting
                        ? _importProgress ?? 'Đang nhập sách...'
                        : 'Bổ sung tối đa 200 sách mỗi thể loại',
                  ),
                ),
              ),
              const SizedBox(height: 12),
              AppSearchBar(
                controller: _search,
                hint: 'Tìm tên sách, tác giả, ISBN',
                onChanged: (v) => setState(() => _query = v.trim()),
                onClear: () => setState(() => _query = ''),
              ),
              const SizedBox(height: 16),
              if (list.isEmpty)
                const Padding(
                  padding: EdgeInsets.all(32),
                  child: Center(child: Text('Không có đầu sách nào phù hợp.')),
                ),
              for (final b in list) ...[
                _AdminBookTile(
                  book: b,
                  onEdit: () => context.push(AppRoutes.adminBookEdit(b.id)),
                  onDelete: () => _delete(b),
                ),
                const SizedBox(height: 12),
              ],
              if (q.isNotEmpty)
                Container(
                  padding: const EdgeInsets.all(14),
                  decoration: BoxDecoration(
                    color: Colors.white,
                    borderRadius: BorderRadius.circular(16),
                    border: Border.all(color: AppColors.border),
                  ),
                  child: const Text(
                    'Tìm theo tên sách, tác giả hoặc mã ISBN. Chọn "Sửa" để cập nhật thông tin đầu sách.',
                    style:
                        TextStyle(color: AppColors.textSecondary, fontSize: 12),
                  ),
                ),
            ],
          );
        },
      ),
    );
  }
}

class _AdminBookTile extends StatelessWidget {
  const _AdminBookTile(
      {required this.book, required this.onEdit, required this.onDelete});

  final Book book;
  final VoidCallback onEdit;
  final VoidCallback onDelete;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: AppColors.border),
      ),
      child: Row(
        children: [
          BookCover(book: book, height: 84),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(book.title,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: AppTextStyles.titleSerif()),
                Text(book.author,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: AppTextStyles.bodySmall()),
                const SizedBox(height: 4),
                Row(
                  children: [
                    Expanded(child: PriceText(price: book.price)),
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 8,
                        vertical: 4,
                      ),
                      decoration: BoxDecoration(
                        color: book.stock > 5
                            ? AppColors.successSoft
                            : AppColors.warningSoft,
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Text(
                        'SL: ${book.stock}',
                        style: TextStyle(
                          color: book.stock > 5
                              ? AppColors.success
                              : AppColors.warning,
                          fontSize: 11,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 4),
                Row(
                  children: [
                    TextButton.icon(
                      onPressed: onEdit,
                      style: TextButton.styleFrom(
                          padding: EdgeInsets.zero,
                          minimumSize: const Size(0, 32),
                          tapTargetSize: MaterialTapTargetSize.shrinkWrap),
                      icon: const Icon(Icons.edit_outlined, size: 16),
                      label: const Text('Sửa'),
                    ),
                    const Spacer(),
                    IconButton(
                      visualDensity: VisualDensity.compact,
                      onPressed: onDelete,
                      icon: const Icon(Icons.delete_outline,
                          size: 20, color: AppColors.textSecondary),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
