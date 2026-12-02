import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:nookbook/core/config/app_config.dart';
import 'package:nookbook/core/network/api_client.dart';
import 'package:nookbook/core/network/json_utils.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// Sách yêu thích: đồng bộ với backend khi useMock=false.
class FavoritesNotifier extends Notifier<Set<int>> {
  static const _key = 'favorite_book_ids';

  @override
  Set<int> build() {
    _load();
    return <int>{};
  }

  Future<void> _load() async {
    final prefs = await SharedPreferences.getInstance();
    final ids = prefs.getStringList(_key) ?? const <String>[];
    state = ids.map(int.tryParse).whereType<int>().toSet();

    if (!AppConfig.useMock) {
      try {
        final dio = ref.read(dioProvider);
        final res = await dio.get('/favorites');
        final books = extractList(res.data);
        final remoteIds = books
            .map((e) => (e is Map ? e['id'] : null))
            .whereType<num>()
            .map((e) => e.toInt())
            .toSet();
        state = remoteIds;
        await prefs.setStringList(_key, remoteIds.map((e) => '$e').toList());
      } catch (_) {}
    }
  }

  Future<void> toggle(int bookId) async {
    final isFav = state.contains(bookId);
    final next = {...state};
    if (isFav) {
      next.remove(bookId);
    } else {
      next.add(bookId);
    }
    state = next;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setStringList(_key, next.map((e) => '$e').toList());

    if (!AppConfig.useMock) {
      try {
        final dio = ref.read(dioProvider);
        if (isFav) {
          await dio.delete('/favorites/$bookId');
        } else {
          await dio.post('/favorites', data: {'bookId': bookId});
        }
      } catch (_) {}
    }
  }
}

final favoritesProvider =
    NotifierProvider<FavoritesNotifier, Set<int>>(FavoritesNotifier.new);
