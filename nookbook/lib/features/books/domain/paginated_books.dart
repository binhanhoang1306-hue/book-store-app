import 'package:nookbook/features/books/domain/book.dart';

class PaginatedBooks {
  final List<Book> content;
  final int totalElements;
  final int totalPages;
  final int number;
  final bool last;

  PaginatedBooks({
    required this.content,
    required this.totalElements,
    required this.totalPages,
    required this.number,
    required this.last,
  });

  factory PaginatedBooks.fromJson(Map<String, dynamic> json) {
    return PaginatedBooks(
      content: (json['content'] as List)
          .map((e) => Book.fromJson(e as Map<String, dynamic>))
          .toList(),
      totalElements: json['totalElements'] as int,
      totalPages: json['totalPages'] as int,
      number: json['page'] as int,
      last: json['page'] >= (json['totalPages'] as int) - 1,
    );
  }
}
