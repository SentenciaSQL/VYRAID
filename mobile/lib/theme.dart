import 'package:material_ui/material_ui.dart';

class VyraidTheme {
  static const bg = Color(0xFF050814);
  static const panel = Color(0xFF0C1224);
  static const card = Color(0xFF10182E);
  static const cyan = Color(0xFF22E0FF);
  static const blue = Color(0xFF3B82FF);
  static const violet = Color(0xFFA855F7);
  static const muted = Color(0xFF8B97B8);
  static const text = Color(0xFFE8EEFC);

  static ThemeData dark() {
    final base = ThemeData.dark();
    return base.copyWith(
      scaffoldBackgroundColor: bg,
      colorScheme: const ColorScheme.dark(
        primary: cyan,
        secondary: violet,
        surface: panel,
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: Colors.transparent,
        elevation: 0,
        foregroundColor: text,
      ),
      cardTheme: CardThemeData(
        color: card,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(18),
          side: BorderSide(color: Colors.white.withValues(alpha: 0.08)),
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: const Color(0xFF0A1020),
        border: OutlineInputBorder(borderRadius: BorderRadius.circular(14)),
      ),
      bottomNavigationBarTheme: const BottomNavigationBarThemeData(
        backgroundColor: panel,
        selectedItemColor: cyan,
        unselectedItemColor: muted,
        type: BottomNavigationBarType.fixed,
      ),
    );
  }
}
