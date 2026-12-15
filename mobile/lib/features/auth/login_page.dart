import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import '../../core/api_client.dart';
import '../../core/session.dart';

class LoginPage extends StatefulWidget {
  const LoginPage({super.key, required this.api, required this.session});
  final ApiClient api;
  final Session session;

  @override
  State<LoginPage> createState() => _LoginPageState();
}

class _LoginPageState extends State<LoginPage> {
  final email = TextEditingController();
  final password = TextEditingController();
  String? error;
  bool loading = false;

  Future<void> submit() async {
    setState(() { loading = true; error = null; });
    try {
      final data = await widget.api.post<Map<String, dynamic>>('/auth/login', {
        'email': email.text.trim(),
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
            Image.asset('assets/branding/logo.png', height: 88),
            const SizedBox(height: 16),
            const Text('Entrar a VYRAID', style: TextStyle(fontSize: 26, fontWeight: FontWeight.w700)),
            const SizedBox(height: 18),
            TextField(controller: email, decoration: const InputDecoration(labelText: 'Correo'), keyboardType: TextInputType.emailAddress),
            const SizedBox(height: 12),
            TextField(controller: password, decoration: const InputDecoration(labelText: 'Contraseña'), obscureText: true),
            if (error != null) Padding(padding: const EdgeInsets.only(top: 12), child: Text(error!, style: const TextStyle(color: Colors.redAccent))),
            const SizedBox(height: 18),
            FilledButton(onPressed: loading ? null : submit, child: Text(loading ? 'Entrando…' : 'Entrar')),
            TextButton(onPressed: () => context.go('/register'), child: const Text('Crear cuenta')),
          ],
        ),
      ),
    );
  }
}
