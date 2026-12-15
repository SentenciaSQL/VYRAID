import 'package:material_ui/material_ui.dart';
import 'package:flutter_native_splash/flutter_native_splash.dart';
import 'app.dart';
import 'core/session.dart';

Future<void> main() async {
  final widgets = WidgetsFlutterBinding.ensureInitialized();
  FlutterNativeSplash.preserve(widgetsBinding: widgets);
  final session = Session();
  await session.load();
  FlutterNativeSplash.remove();
  runApp(VyraidApp(session: session));
}
