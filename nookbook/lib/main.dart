import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter/material.dart';
import 'package:flutter_facebook_auth/flutter_facebook_auth.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:nookbook/app.dart';
import 'package:nookbook/core/config/app_config.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final prefs = await SharedPreferences.getInstance();
  if (kIsWeb && AppConfig.hasFacebookAppId) {
    await FacebookAuth.instance.webAndDesktopInitialize(
      appId: AppConfig.facebookAppId,
      cookie: true,
      xfbml: true,
      version: 'v27.0',
    );
  }
  runApp(ProviderScope(
    overrides: [
      sharedPreferencesProvider.overrideWithValue(prefs),
    ],
    child: const NookBookApp(),
  ));
}
