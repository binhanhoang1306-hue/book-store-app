import 'package:flutter_test/flutter_test.dart';
import 'package:nookbook/features/books/data/book_repository.dart';
import 'package:nookbook/features/books/domain/book.dart';
import 'package:nookbook/features/books/domain/paginated_books.dart';

void main() {
  test('Pagination: load page 0, then page 1', () async {
    final repo = MockBookRepository();
    final page0 = await repo.getBooksPaginated(page: 0, size: 2);
    expect(page0.content.length, 2);
    expect(page0.number, 0);
    expect(page0.last, false);

    final page1 = await repo.getBooksPaginated(page: 1, size: 2);
    expect(page1.content.length, 2);
    expect(page1.number, 1);
    expect(page1.last, true);
  });
}
