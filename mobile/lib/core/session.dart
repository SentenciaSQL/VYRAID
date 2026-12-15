import 'package:flutter/foundation.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:shared_preferences/shared_preferences.dart';

class Session extends ChangeNotifier {
  static const _access = 'access';
  static const _refresh = 'refresh';
  static const _name = 'displayName';
  static const _onboarded = 'onboarded';

  final FlutterSecureStorage _secure = const FlutterSecureStorage();
  String? accessToken;
  String? displayName;
  bool onboarded = false;
  bool ready = false;

  bool get authenticated => accessToken != null && accessToken!.isNotEmpty;

  Future<void> load() async {
    accessToken = await _secure.read(key: _access);
    displayName = await _secure.read(key: _name);
    final prefs = await SharedPreferences.getInstance();
    onboarded = prefs.getBool(_onboarded) ?? false;
    ready = true;
    notifyListeners();
  }

  Future<void> saveAuth({required String token, required String refresh, required String name}) async {
    accessToken = token;
    displayName = name;
    await _secure.write(key: _access, value: token);
    await _secure.write(key: _refresh, value: refresh);
    await _secure.write(key: _name, value: name);
    notifyListeners();
  }

  Future<void> completeOnboarding() async {
    onboarded = true;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setBool(_onboarded, true);
    notifyListeners();
  }

  Future<void> logout() async {
    accessToken = null;
    displayName = null;
    await _secure.deleteAll();
    notifyListeners();
  }
}
