import 'package:material_ui/material_ui.dart';
import 'package:go_router/go_router.dart';
import '../../core/api_client.dart';
import '../../core/session.dart';
import '../dashboard/home_tab.dart';
import '../games/games_tab.dart';
import '../inventory/inventory_tab.dart';
import '../matches/matches_tab.dart';
import '../settings/settings_tab.dart';

class ShellPage extends StatelessWidget {
  const ShellPage({super.key, required this.api, required this.session, required this.tab});
  final ApiClient api;
  final Session session;
  final String tab;

  static const tabs = ['dashboard', 'games', 'inventory', 'matches', 'settings'];

  @override
  Widget build(BuildContext context) {
    final index = tabs.contains(tab) ? tabs.indexOf(tab) : 0;
    final pages = [
      HomeTab(api: api),
      GamesTab(api: api),
      InventoryTab(api: api),
      MatchesTab(api: api),
      SettingsTab(api: api, session: session),
    ];
    return Scaffold(
      body: IndexedStack(index: index, children: pages),
      bottomNavigationBar: NavigationBar(
        selectedIndex: index,
        onDestinationSelected: (i) => context.go('/app/${tabs[i]}'),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.dashboard_outlined), label: 'Panel'),
          NavigationDestination(icon: Icon(Icons.sports_esports_outlined), label: 'Juegos'),
          NavigationDestination(icon: Icon(Icons.inventory_2_outlined), label: 'Inventario'),
          NavigationDestination(icon: Icon(Icons.history), label: 'Partidas'),
          NavigationDestination(icon: Icon(Icons.settings_outlined), label: 'Ajustes'),
        ],
      ),
    );
  }
}
