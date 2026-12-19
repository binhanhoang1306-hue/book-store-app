import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nookbook/app.dart';

void main() {
  test('ThemeMode: persist to SharedPreferences', () async {
    SharedPreferences.setMockInitialValues({});
    final prefs = await SharedPreferences.getInstance();
    final notifier = ThemeModeNotifier(prefs);
    
    // Default is light (0)
    expect(notifier.state, ThemeMode.light);
    
    notifier.setThemeMode(ThemeMode.dark);
    expect(notifier.state, ThemeMode.dark);
    expect(prefs.getInt('themeMode'), ThemeMode.dark.index);
  });
}
