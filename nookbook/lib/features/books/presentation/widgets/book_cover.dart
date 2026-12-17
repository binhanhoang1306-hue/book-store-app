import 'package:flutter/material.dart';
import 'package:nookbook/core/theme/app_colors.dart';
import 'package:nookbook/core/config/app_config.dart';
import 'package:nookbook/features/books/domain/book.dart';

/// Ảnh bìa: hỗ trợ URL mạng, asset trong máy, hoặc ô giữ chỗ khi chưa có ảnh.
class BookCover extends StatelessWidget {
  const BookCover({super.key, required this.book, this.height = 136});

  final Book book;
  final double height;

  @override
  Widget build(BuildContext context) {
    final url = book.coverImage;
    final placeholder = _CoverPlaceholder(title: book.title);

    Widget image;
    if (url == null || url.isEmpty) {
      image = placeholder;
    } else if (url.startsWith('assets/')) {
      image = Image.asset(
        url,
        fit: BoxFit.contain,
        width: double.infinity,
        height: double.infinity,
        errorBuilder: (_, __, ___) => placeholder,
      );
    } else {
      final resolvedUrl = url.startsWith('/api/')
          ? AppConfig.baseUrl.substring(
                0,
                AppConfig.baseUrl.length - '/api'.length,
              ) +
              url
          : url;
      image = Image.network(
        resolvedUrl,
        fit: BoxFit.contain,
        width: double.infinity,
        height: double.infinity,
        frameBuilder: (context, child, frame, wasSynchronouslyLoaded) {
          if (wasSynchronouslyLoaded || frame != null) return child;
          return const Center(
            child: CircularProgressIndicator(strokeWidth: 2),
          );
        },
        errorBuilder: (_, __, ___) => placeholder,
      );
    }
    return SizedBox(
      width: height * 2 / 3,
      height: height,
      child: ClipRRect(
        borderRadius: BorderRadius.circular(6),
        child: ColoredBox(
          color: Colors.white,
          child: image,
        ),
      ),
    );
  }
}

class _CoverPlaceholder extends StatelessWidget {
  const _CoverPlaceholder({required this.title});

  final String title;

  @override
  Widget build(BuildContext context) {
    return AspectRatio(
      aspectRatio: 2 / 3,
      child: Container(
        padding: const EdgeInsets.all(8),
        decoration: BoxDecoration(
          color: AppColors.primarySoft,
          borderRadius: BorderRadius.circular(6),
        ),
        alignment: Alignment.center,
        child: Text(
          title,
          textAlign: TextAlign.center,
          maxLines: 4,
          overflow: TextOverflow.ellipsis,
          style: const TextStyle(
            fontSize: 12,
            fontWeight: FontWeight.w600,
            color: AppColors.primary,
          ),
        ),
      ),
    );
  }
}
