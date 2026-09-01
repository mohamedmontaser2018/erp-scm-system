import 'package:shared_preferences/shared_preferences.dart';

/// Persists the JWT access token (and lightweight session info) across app
/// restarts using SharedPreferences.
class TokenStorage {
  static const _accessTokenKey = 'erp_scm_access_token';
  static const _usernameKey = 'erp_scm_username';
  static const _permissionsKey = 'erp_scm_permissions';

  Future<void> saveSession({
    required String accessToken,
    required String username,
    required List<String> permissions,
  }) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_accessTokenKey, accessToken);
    await prefs.setString(_usernameKey, username);
    await prefs.setStringList(_permissionsKey, permissions);
  }

  Future<String?> readAccessToken() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_accessTokenKey);
  }

  Future<String?> readUsername() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_usernameKey);
  }

  Future<List<String>> readPermissions() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getStringList(_permissionsKey) ?? const [];
  }

  Future<void> clear() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_accessTokenKey);
    await prefs.remove(_usernameKey);
    await prefs.remove(_permissionsKey);
  }
}
