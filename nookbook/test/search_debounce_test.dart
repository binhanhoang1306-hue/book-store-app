import 'package:flutter_test/flutter_test.dart';
import 'dart:async';

void main() {
  test('Search debounce', () async {
    int callCount = 0;
    Timer? debounce;
    void run(String q) {
      callCount++;
    }
    void onChanged(String q) {
      debounce?.cancel();
      debounce = Timer(const Duration(milliseconds: 500), () => run(q));
    }

    onChanged("a");
    onChanged("ab");
    onChanged("abc");
    
    await Future.delayed(const Duration(milliseconds: 600));
    
    expect(callCount, 1);
  });
}
