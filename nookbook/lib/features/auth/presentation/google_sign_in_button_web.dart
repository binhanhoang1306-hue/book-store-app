import 'package:google_sign_in_web/web_only.dart'
    show requestServerAuthCode;

Future<String?> requestGoogleAuthorizationCode() => requestServerAuthCode();
