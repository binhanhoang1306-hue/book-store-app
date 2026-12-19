import 'package:nookbook/features/books/domain/paginated_books.dart';
import 'package:dio/dio.dart';
import 'package:nookbook/core/network/json_utils.dart';
import 'package:nookbook/features/books/domain/book.dart';
import 'package:nookbook/features/books/domain/book_category.dart';
import 'package:nookbook/features/books/domain/category_import_result.dart';

/// Giao diện (UI) chỉ biết lớp này, không biết dữ liệu đến từ mock hay API.
abstract class BookRepository {
  Future<List<Book>> getBooks();
  Future<PaginatedBooks> getBooksPaginated({int page = 0, int size = 20});
  Future<Book> getBook(int id);
  Future<List<Book>> search(String query, {CancelToken? cancelToken});
  Future<List<Book>> searchExternal(String query, {CancelToken? cancelToken});
  Future<Book> importExternalBook(String isbn);
  Future<CategoryImportResult> importCategoryBooks(
    int categoryId, {
    required int targetCount,
  });
  Future<List<BookCategory>> getCategories();
  Future<List<Book>> getBooksByCategory(int categoryId);
  Future<PaginatedBooks> getBooksByCategoryPaginated(int categoryId, {int page = 0, int size = 20});
  Future<List<Book>> getNewArrivals();
  Future<List<Book>> getRecommended();

  // --- Quản trị viên ---
  Future<Book> createBook(Book book);
  Future<Book> updateBook(Book book);
  Future<void> deleteBook(int id);
  Future<BookCategory> createCategory(
      {required String name, String? description});
  Future<BookCategory> updateCategory(int id,
      {required String name, String? description});
  Future<void> deleteCategory(int id);
}

bool _matches(Book b, String query) {
  final words = query
      .toLowerCase()
      .trim()
      .split(RegExp(r'\s+'))
      .where((word) => word.isNotEmpty)
      .toList();
  if (words.isEmpty) return true;
  final haystack = '${b.title} ${b.author} ${b.isbn ?? ''}'.toLowerCase();
  return words.every(haystack.contains);
}

/// ---------------- DỮ LIỆU GIẢ (theo ảnh thiết kế) ----------------
class MockBookRepository implements BookRepository {
  static final List<Book> _books = [
    const Book(
      id: 1,
      title: 'Nhà giả kim',
      author: 'Paulo Coelho',
      price: 129000,
      isbn: '9786045888947',
      description:
          'Theo chân chàng chăn cừu Santiago trên hành trình tìm kho báu — và học cách lắng nghe tiếng nói của trái tim mình.',
      coverImage: 'assets/images/nha_gia_kim.png',
      categoryIds: [1, 2],
      rating: 4.9,
      ratingCount: 128,
      stock: 15,
    ),
    const Book(
      id: 2,
      title: 'Cây cam ngọt của tôi',
      author: 'José Mauro de Vasconcelos',
      price: 110000,
      isbn: '9786045893456',
      description: 'Câu chuyện về cậu bé Zezé và cây cam ngọt trong vườn nhà.',
      coverImage: 'assets/images/cay_cam_ngot.png',
      categoryIds: [1, 4],
      stock: 20,
    ),
    const Book(
      id: 3,
      title: '1984',
      author: 'George Orwell',
      price: 170000,
      isbn: '9786045811122',
      description: 'Tiểu thuyết kinh điển về xã hội bị giám sát toàn diện.',
      coverImage: 'assets/images/1984.png',
      categoryIds: [1, 5],
      stock: 8,
    ),
    const Book(
      id: 4,
      title: 'Hoàng tử bé',
      author: 'Antoine de Saint-Exupéry',
      price: 98000,
      isbn: '9786045877731',
      description: 'Câu chuyện nhỏ về một hoàng tử đến từ tiểu hành tinh B612.',
      coverImage: 'assets/images/hoang_tu_be.png',
      categoryIds: [1, 4],
      stock: 12,
    ),
  ];

  static final List<BookCategory> _categories = [
    const BookCategory(
        id: 1,
        name: 'Văn học',
        description: 'Những câu chuyện nuôi dưỡng tâm hồn.',
        bookCount: 4),
    const BookCategory(id: 2, name: 'Phát triển bản thân', bookCount: 1),
    const BookCategory(id: 3, name: 'Kinh tế', bookCount: 0),
    const BookCategory(id: 4, name: 'Thiếu nhi', bookCount: 2),
    const BookCategory(id: 5, name: 'Lịch sử', bookCount: 1),
    const BookCategory(id: 6, name: 'Nghệ thuật', bookCount: 0),
  ];

  static int _nextBookId = 5;
  static int _nextCategoryId = 7;

  /// Cho các repository giả khác tra cứu sách theo id.
  static Book? byId(int id) {
    for (final b in _books) {
      if (b.id == id) return b;
    }
    return null;
  }

  Future<T> _delay<T>(T value) async {
    await Future.delayed(const Duration(milliseconds: 300));
    return value;
  }

  @override
  Future<List<Book>> getBooks() => _delay(List<Book>.of(_books));

  @override
  Future<PaginatedBooks> getBooksPaginated({int page = 0, int size = 20}) {
    final start = page * size;
    final end = start + size;
    final content = start >= _books.length
        ? <Book>[]
        : _books.sublist(start, end > _books.length ? _books.length : end);
    final totalPages = (_books.length / size).ceil();
    return _delay(PaginatedBooks(
      content: content,
      totalElements: _books.length,
      totalPages: totalPages,
      number: page,
      last: page >= totalPages - 1,
    ));
  }

  @override
  Future<Book> getBook(int id) {
    final b = byId(id);
    if (b == null) throw Exception('Không tìm thấy sách');
    return _delay(b);
  }

  @override
  Future<List<Book>> search(String query, {CancelToken? cancelToken}) =>
      _delay(_books.where((b) => _matches(b, query)).toList());

  @override
  Future<List<Book>> searchExternal(String query, {CancelToken? cancelToken}) => _delay(const []);

  @override
  Future<Book> importExternalBook(String isbn) =>
      throw UnsupportedError('Import ngoài không hỗ trợ trong chế độ mock');

  @override
  Future<CategoryImportResult> importCategoryBooks(
    int categoryId, {
    required int targetCount,
  }) =>
      throw UnsupportedError('Import ngoài không hỗ trợ trong chế độ mock');

  @override
  Future<List<BookCategory>> getCategories() =>
      _delay(List<BookCategory>.of(_categories));

  @override
  Future<List<Book>> getBooksByCategory(int categoryId) =>
      _delay(_books.where((b) => b.categoryIds.contains(categoryId)).toList());

  @override
  Future<PaginatedBooks> getBooksByCategoryPaginated(int categoryId, {int page = 0, int size = 20}) {
    final filtered = _books.where((b) => b.categoryIds.contains(categoryId)).toList();
    final start = page * size;
    final end = start + size;
    final content = start >= filtered.length
        ? <Book>[]
        : filtered.sublist(start, end > filtered.length ? filtered.length : end);
    final totalPages = (filtered.length / size).ceil();
    return _delay(PaginatedBooks(
      content: content,
      totalElements: filtered.length,
      totalPages: totalPages,
      number: page,
      last: page >= totalPages - 1,
    ));
  }

  @override
  Future<List<Book>> getNewArrivals() =>
      _delay(List<Book>.of(_books.reversed.take(4)));

  @override
  Future<List<Book>> getRecommended() => _delay(List<Book>.of(_books.take(4)));

  @override
  Future<Book> createBook(Book book) async {
    final created = Book(
      id: _nextBookId++,
      title: book.title,
      author: book.author,
      price: book.price,
      isbn: book.isbn,
      description: book.description,
      coverImage: book.coverImage,
      categoryIds: book.categoryIds,
      stock: book.stock,
    );
    _books.add(created);
    return _delay(created);
  }

  @override
  Future<Book> updateBook(Book book) async {
    final i = _books.indexWhere((b) => b.id == book.id);
    if (i >= 0) _books[i] = book;
    return _delay(book);
  }

  @override
  Future<void> deleteBook(int id) async {
    _books.removeWhere((b) => b.id == id);
    await _delay(null);
  }

  @override
  Future<BookCategory> createCategory(
      {required String name, String? description}) async {
    final c = BookCategory(
        id: _nextCategoryId++,
        name: name,
        description: description,
        bookCount: 0);
    _categories.add(c);
    return _delay(c);
  }

  @override
  Future<BookCategory> updateCategory(int id,
      {required String name, String? description}) async {
    final c = BookCategory(id: id, name: name, description: description);
    final i = _categories.indexWhere((e) => e.id == id);
    if (i >= 0) _categories[i] = c;
    return _delay(c);
  }

  @override
  Future<void> deleteCategory(int id) async {
    _categories.removeWhere((c) => c.id == id);
    await _delay(null);
  }
}

/// ---------------- GỌI BACKEND THẬT ----------------
class ApiBookRepository implements BookRepository {
  ApiBookRepository(this._dio);

  final Dio _dio;

  List<Book> _parseBooks(dynamic data) => extractList(data)
      .map((e) => Book.fromJson(e as Map<String, dynamic>))
      .toList();

  // @override
  // Future<List<Book>> getBooks() async {
  //   final res = await _dio.get('/books');
  //   return _parseBooks(res.data);
  // }

  // @override
  // Future<Book> getBook(int id) async {
  //   final res = await _dio.get('/books/$id');
  //   return Book.fromJson(res.data as Map<String, dynamic>);
  // }

  // @override
  // Future<List<Book>> search(String query) async {
  //   final trimmedQuery = query.trim();
  //   if (trimmedQuery.isEmpty) return const [];
  //   final res = await _dio.get(
  //     '/books/search',
  //     queryParameters: {'q': trimmedQuery, 'size': 10},
  //   );
  //   return _parseBooks(res.data);
  // }
  @override
  Future<List<Book>> getBooks() async {
    final res = await _dio.get(
      '/books',
      queryParameters: {'size': 1000},
    );
    return _parseBooks(res.data);
  }

  @override
  Future<PaginatedBooks> getBooksPaginated({int page = 0, int size = 20}) async {
    final res = await _dio.get(
      '/books',
      queryParameters: {'page': page, 'size': size},
    );
    return PaginatedBooks.fromJson(res.data as Map<String, dynamic>);
  }

  @override
  Future<Book> getBook(int id) async {
    final res = await _dio.get('/books/$id');
    return Book.fromJson(res.data as Map<String, dynamic>);
  }

  @override
  Future<List<Book>> search(String query, {CancelToken? cancelToken}) async {
    final trimmedQuery = query.trim();
    if (trimmedQuery.isEmpty) return const [];
    final res = await _dio.get(
      '/books/search',
      queryParameters: {'q': trimmedQuery, 'size': 50},
      cancelToken: cancelToken,
    );
    return _parseBooks(res.data);
  }

  @override
  Future<List<Book>> searchExternal(String query, {CancelToken? cancelToken}) async {
    try {
      final res = await _dio.get(
        '/books/external/search',
        queryParameters: {'q': query, 'limit': 10},
        cancelToken: cancelToken,
      );
      return _parseBooks(res.data);
    } catch (_) {
      return const [];
    }
  }

  @override
  Future<Book> importExternalBook(String isbn) async {
    final res = await _dio.post(
      '/books/external/import-one',
      queryParameters: {'isbn': isbn},
    );
    return Book.fromJson(res.data as Map<String, dynamic>);
  }

  @override
  Future<CategoryImportResult> importCategoryBooks(
    int categoryId, {
    required int targetCount,
  }) async {
    final res = await _dio.post(
      '/books/external/import-category/$categoryId',
      queryParameters: {'targetCount': targetCount},
      options: Options(
        connectTimeout: const Duration(minutes: 2),
        receiveTimeout: const Duration(minutes: 2),
      ),
    );
    return CategoryImportResult.fromJson(res.data as Map<String, dynamic>);
  }

  @override
  Future<List<BookCategory>> getCategories() async {
    final res = await _dio.get('/categories');
    return extractList(res.data)
        .map((e) => BookCategory.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  @override
  Future<List<Book>> getBooksByCategory(int categoryId) async {
    final res = await _dio.get('/categories/$categoryId/books', queryParameters: {'size': 1000});
    return _parseBooks(res.data);
  }

  @override
  Future<PaginatedBooks> getBooksByCategoryPaginated(int categoryId, {int page = 0, int size = 20}) async {
    final res = await _dio.get(
      '/categories/$categoryId/books',
      queryParameters: {'page': page, 'size': size},
    );
    return PaginatedBooks.fromJson(res.data as Map<String, dynamic>);
  }

  @override
  Future<List<Book>> getNewArrivals() async {
    final res = await _dio.get('/books/new-arrivals');
    return _parseBooks(res.data);
  }

  @override
  Future<List<Book>> getRecommended() async {
    final res = await _dio.get('/books/recommended');
    return _parseBooks(res.data);
  }

  @override
  Future<Book> createBook(Book book) async {
    final res = await _dio.post('/books', data: book.toRequestJson());
    return Book.fromJson(res.data as Map<String, dynamic>);
  }

  @override
  Future<Book> updateBook(Book book) async {
    final res = await _dio.put('/books/${book.id}', data: book.toRequestJson());
    return Book.fromJson(res.data as Map<String, dynamic>);
  }

  @override
  Future<void> deleteBook(int id) async {
    await _dio.delete('/books/$id');
  }

  @override
  Future<BookCategory> createCategory(
      {required String name, String? description}) async {
    final res = await _dio
        .post('/categories', data: {'name': name, 'description': description});
    return BookCategory.fromJson(res.data as Map<String, dynamic>);
  }

  @override
  Future<BookCategory> updateCategory(int id,
      {required String name, String? description}) async {
    final res = await _dio.put('/categories/$id',
        data: {'name': name, 'description': description});
    return BookCategory.fromJson(res.data as Map<String, dynamic>);
  }

  @override
  Future<void> deleteCategory(int id) async {
    await _dio.delete('/categories/$id');
  }
}
