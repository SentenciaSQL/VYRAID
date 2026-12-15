import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import 'core/api_client.dart';
import 'core/session.dart';
import 'features/auth/login_page.dart';
import 'features/auth/register_page.dart';
import 'features/onboarding/onboarding_page.dart';
import 'features/shell/shell_page.dart';
import 'theme.dart';

class VyraidApp extends StatelessWidget {
  const VyraidApp({super.key, required this.session});
  final Session session;

  @override
  Widget build(BuildContext context) {
    final api = ApiClient(session);
    final router = GoRouter(
      refreshListenable: session,
      initialLocation: '/splash-gate',
      redirect: (context, state) {
        final loc = state.matchedLocation;
        if (!session.ready) return null;
        if (!session.onboarded && loc != '/onboarding') return '/onboarding';
        if (session.onboarded && !session.authenticated && loc != '/login' && loc != '/register') {
          return '/login';
        }
        if (session.authenticated && (loc == '/login' || loc == '/register' || loc == '/onboarding' || loc == '/splash-gate')) {
          return '/app/dashboard';
        }
        if (loc == '/splash-gate') return session.onboarded ? (session.authenticated ? '/app/dashboard' : '/login') : '/onboarding';
        return null;
      },
      routes: [
        GoRoute(path: '/splash-gate', builder: (_, _) => const SizedBox.shrink()),
        GoRoute(path: '/onboarding', builder: (_, _) => OnboardingPage(session: session)),
        GoRoute(path: '/login', builder: (_, _) => LoginPage(api: api, session: session)),
        GoRoute(path: '/register', builder: (_, _) => RegisterPage(api: api, session: session)),
        GoRoute(path: '/app/:tab', builder: (_, state) => ShellPage(api: api, session: session, tab: state.pathParameters['tab'] ?? 'dashboard')),
      ],
    );
    return MaterialApp.router(
      title: 'VYRAID',
      debugShowCheckedModeBanner: false,
      theme: VyraidTheme.dark(),
      routerConfig: router,
    );
  }
}
