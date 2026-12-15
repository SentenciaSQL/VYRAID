import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import '../../core/api_client.dart';
import '../../core/session.dart';

class RegisterPage extends StatefulWidget {
  const RegisterPage({super.key, required this.api, required this.session});
  final ApiClient api;
  final Session session;

  @override
  State<RegisterPage> createState() => _RegisterPageState();
}

class _RegisterPageState extends State<RegisterPage> {
  final email = TextEditingController();
  final name = TextEditingController();
  final password = TextEditingController();
  String? error;
  bool loading = false;

  Future<void> submit() async {
    setState(() { loading = true; error = null; });
    try {
      final data = await widget.api.post<Map<String, dynamic>>('/auth/register', {
        'email': email.text.trim(),
        'displayName': name.text.trim(),
        'password': password.text,
      });
      await widget.session.saveAuth(
        token: data['accessToken'],
        refresh: data['refreshToken'],
        name: data['displayName'],
      );
    } catch (e) {
      setState(() { error = e.toString(); loading = false; });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.all(24),
          children: [
            Image.asset('assets/branding/symbol.png', height: 72),
            const SizedBox(height: 12),
            const Text('Crear cuenta', style: TextStyle(fontSize: 26, fontWeight: FontWeight.w700)),
            const SizedBox(height: 18),
            TextField(controller: name, decoration: const InputDecoration(labelText: 'Nombre visible')),
            const SizedBox(height: 12),
            TextField(controller: email, decoration: const InputDecoration(labelText: 'Correo')),
            const SizedBox(height: 12),
            TextField(controller: password, decoration: const InputDecoration(labelText: 'Contraseña'), obscureText: true),
            if (error != null) Padding(padding: const EdgeInsets.only(top: 12), child: Text(error!, style: const TextStyle(color: Colors.redAccent))),
            const SizedBox(height: 18),
            FilledButton(onPressed: loading ? null : submit, child: Text(loading ? 'Creando…' : 'Crear cuenta')),
            TextButton(onPressed: () => context.go('/login'), child: const Text('Ya tengo cuenta')),
          ],
        ),
      ),
    );
  }
}
