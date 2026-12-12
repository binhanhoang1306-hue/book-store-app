import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:nookbook/core/network/api_error.dart';
import 'package:nookbook/core/router/app_routes.dart';
import 'package:nookbook/theme/app_colors.dart';
import 'package:nookbook/theme/app_text_styles.dart';
import 'package:nookbook/widgets/empty_state.dart';
import 'package:nookbook/widgets/price_text.dart';
import 'package:nookbook/core/widgets/app_search_bar.dart';
import 'package:nookbook/core/widgets/error_view.dart';
import 'package:nookbook/core/widgets/pill_chip.dart';
import 'package:nookbook/features/books/application/book_providers.dart';
import 'package:nookbook/features/books/domain/book.dart';
import 'package:nookbook/features/books/presentation/widgets/book_grid.dart';
import 'package:nookbook/features/books/presentation/widgets/book_cover.dart';

enum _Scope { all, title, author }

/// Màn 04 "Kết quả tìm kiếm" + màn 05 "Tìm kiếm không có kết quả".
class SearchPage extends ConsumerStatefulWidget {
  const SearchPage({super.key});

  @override
  ConsumerState<SearchPage> createState() => _SearchPageState();
}

class _SearchPageState extends ConsumerState<SearchPage> {
  final _controller = TextEditingController();
  String _query = '';
  _Scope _scope = _Scope.all;

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  void _run(String q) {
    _controller.text = q;
    _controller.selection = TextSelection.collapsed(offset: q.length);
    setState(() => _query = q.trim());
  }

  List<Book> _scoped(List<Book> list) {
    final q = _query.toLowerCase();
    final words =
        q.split(RegExp(r'\s+')).where((word) => word.isNotEmpty).toList();
    bool matches(Book book, String source) => words.every(source.contains);
    return switch (_scope) {
      _Scope.all => list
          .where((b) => matches(
              b, '${b.title} ${b.author} ${(b.isbn ?? '')}'.toLowerCase()))
          .toList(),
      _Scope.title =>
        list.where((b) => matches(b, b.title.toLowerCase())).toList(),
      _Scope.author =>
        list.where((b) => matches(b, b.author.toLowerCase())).toList(),
    };
  }

  @override
  Widget build(BuildContext context) {
    final results = _query.isEmpty
    ? null
    : ref.watch(searchResultsProvider(_query));

    return Scaffold(
      appBar: AppBar(title: const Text('Tìm kiếm')),
      body: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 20),
        child: Column(
          children: [
            AppSearchBar(
              controller: _controller,
              autofocus: true,
              onSubmitted: (v) => setState(() => _query = v.trim()),
              onClear: () => setState(() => _query = ''),
            ),
            const SizedBox(height: 12),
            Expanded(
              child: results == null
                  ? const Center(
                      child: Text('Nhập tên sách hoặc tác giả rồi bấm tìm.'))
                  : results.when(
                      loading: () =>
                          const Center(child: CircularProgressIndicator()),
                      error: (e, _) => ErrorView(
                        message: errorMessage(e),
                        onRetry: () => ref.invalidate(booksProvider),
                      ),
                      data: (raw) {
                        final list = _scoped(raw);
                        final externalAsync =
                            ref.watch(externalSearchResultsProvider(_query));
                        if (list.isEmpty && externalAsync.isLoading) {
                          return const Center(
                              child: CircularProgressIndicator());
                        }
                        final external = externalAsync.valueOrNull ?? const <Book>[];
                        return (list.isEmpty && external.isEmpty)
                            ? _NoResults(onSuggestion: _run)
                            : _Results(
                                query: _query,
                                list: list,
                                externalList: external,
                                scope: _scope,
                                onScope: (s) => setState(() => _scope = s),
                              );
                      },
                    ),
            ),
          ],
        ),
      ),
    );
  }
}

class _Results extends ConsumerWidget {
  const _Results({
    required this.query,
    required this.list,
    required this.externalList,
    required this.scope,
    required this.onScope,
  });

  final String query;
  final List<Book> list;
  final List<Book> externalList;
  final _Scope scope;
  final ValueChanged<_Scope> onScope;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final theme = Theme.of(context);
    final all = ref.watch(booksProvider).valueOrNull ?? const <Book>[];
    final ids = list.map((b) => b.id).toSet();
    final suggestions = all.where((b) => !ids.contains(b.id)).take(2).toList();

    return ListView(
      padding: const EdgeInsets.only(bottom: 24),
      children: [
        Text(
          '${list.length + externalList.length} kết quả cho "$query"',
          style: theme.textTheme.bodySmall
              ?.copyWith(color: AppColors.textSecondary),
        ),
        const SizedBox(height: 12),
        Row(
          children: [
            PillChip(
                label: 'Tất cả',
                selected: scope == _Scope.all,
                onTap: () => onScope(_Scope.all)),
            const SizedBox(width: 8),
            PillChip(
                label: 'Sách',
                selected: scope == _Scope.title,
                onTap: () => onScope(_Scope.title)),
            const SizedBox(width: 8),
            PillChip(
                label: 'Tác giả',
                selected: scope == _Scope.author,
                onTap: () => onScope(_Scope.author)),
          ],
        ),
        const SizedBox(height: 16),
        for (final b in list) ...[
          _ResultTile(book: b),
          const SizedBox(height: 12),
        ],
        if (externalList.isNotEmpty) ...[
          const SizedBox(height: 12),
          Text('Tìm thấy từ thư viện trực tuyến',
              style: AppTextStyles.headline()),
          const SizedBox(height: 8),
          for (final b in externalList) ...[
            _ResultTile(book: b, isExternal: true),
            const SizedBox(height: 12),
          ],
        ],
        if (suggestions.isNotEmpty) ...[
          const SizedBox(height: 12),
          Text('Bạn có thể thích', style: theme.textTheme.headlineSmall),
          const SizedBox(height: 12),
          BookGrid(books: suggestions),
          const SizedBox(height: 12),
          Text(
            'Thử tìm theo tên tác giả hoặc thể loại để khám phá thêm.',
            style: theme.textTheme.bodySmall
                ?.copyWith(color: AppColors.textSecondary),
          ),
        ],
      ],
    );
  }
}

class _NoResults extends ConsumerWidget {
  const _NoResults({required this.onSuggestion});

  final ValueChanged<String> onSuggestion;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final categories = ref.watch(categoriesProvider).valueOrNull ?? const [];
    final books = ref.watch(booksProvider).valueOrNull ?? const <Book>[];
    return ListView(
      children: [
        EmptyState(
          icon: Icons.search_off,
          title: 'Chưa tìm thấy cuốn sách này',
          message:
              'Thử kiểm tra chính tả, rút ngắn từ khóa hoặc tìm theo tên tác giả nhé.',
          buttonLabel: 'Khám phá tủ sách',
          onButtonPressed: () => context.go(AppRoutes.categoryBooks),
        ),
        if (categories.isNotEmpty || books.isNotEmpty) ...[
          const Text('Gợi ý dành cho bạn',
              style: TextStyle(color: AppColors.textSecondary, fontSize: 13)),
          const SizedBox(height: 8),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              for (final c in categories.take(2))
                PillChip(
                  label: c.name,
                  onTap: () => context.go(
                    Uri(
                      path: AppRoutes.categoryBooks,
                      queryParameters: {'id': '${c.id}', 'name': c.name},
                    ).toString(),
                  ),
                ),
              for (final b in books.take(1))
                PillChip(label: b.title, onTap: () => onSuggestion(b.title)),
            ],
          ),
        ],
      ],
    );
  }
}

class _ResultTile extends ConsumerWidget {
  const _ResultTile({required this.book, this.isExternal = false});

  final Book book;
  final bool isExternal;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    Future<void> importAndOpen() async {
      if (book.isbn == null || book.isbn!.isEmpty) return;
      try {
        final imported = await ref
            .read(bookRepositoryProvider)
            .importExternalBook(book.isbn!);
        ref.invalidate(booksProvider);
        if (context.mounted) {
          context.push(AppRoutes.bookDetail(imported.id));
        }
      } catch (e) {
        if (context.mounted) {
          ScaffoldMessenger.of(context).showSnackBar(
            SnackBar(content: Text(errorMessage(e))),
          );
        }
      }
    }

    return Card(
      elevation: 0,
      margin: EdgeInsets.zero,
      color: Colors.white,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: const BorderSide(color: AppColors.border),
      ),
      child: InkWell(
        borderRadius: BorderRadius.circular(16),
        onTap: isExternal
            ? importAndOpen
            : () => context.push(AppRoutes.bookDetail(book.id)),
        child: Padding(
          padding: const EdgeInsets.all(12),
          child: Row(
            children: [
              BookCover(book: book, height: 88),
              const SizedBox(width: 16),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(book.title,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                        style: AppTextStyles.titleSerif()),
                    const SizedBox(height: 4),
                    Text(book.author, style: AppTextStyles.bodySmall()),
                    const SizedBox(height: 6),
                    if (book.price > 0)
                      PriceText(price: book.price)
                    else
                      Text(
                        'Giá chưa cập nhật',
                        style: AppTextStyles.bodySmall(
                          color: AppColors.textSecondary,
                        ),
                      ),
                    if (isExternal) ...[
                      const SizedBox(height: 8),
                      Text(
                        'Nhấn để xem chi tiết',
                        style: AppTextStyles.bodySmall(
                          color: AppColors.primary,
                        ),
                      ),
                    ],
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

void _showExternalBookSheet(BuildContext context, Book book) {
  showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    showDragHandle: true,
    builder: (ctx) => SafeArea(
      child: Padding(
        padding: const EdgeInsets.fromLTRB(20, 4, 20, 24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                BookCover(book: book, height: 120),
                const SizedBox(width: 16),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(book.title, style: AppTextStyles.titleSerif()),
                      const SizedBox(height: 4),
                      Text(book.author, style: AppTextStyles.bodySmall()),
                      if (book.isbn != null && book.isbn!.isNotEmpty) ...[
                        const SizedBox(height: 4),
                        Text(
                          'ISBN: ${book.isbn}',
                          style: AppTextStyles.bodySmall(
                            color: AppColors.textSecondary,
                          ),
                        ),
                      ],
                      const SizedBox(height: 8),
                      PriceText(price: book.price),
                    ],
                  ),
                ),
              ],
            ),
            if (book.description != null && book.description!.isNotEmpty) ...[
              const SizedBox(height: 16),
              Text(
                book.description!,
                maxLines: 6,
                overflow: TextOverflow.ellipsis,
                style: Theme.of(ctx).textTheme.bodyMedium,
              ),
            ],
          ],
        ),
      ),
    ),
  );
}
