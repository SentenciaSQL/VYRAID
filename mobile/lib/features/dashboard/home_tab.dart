import 'package:material_ui/material_ui.dart';
import '../../core/api_client.dart';
import '../../theme.dart';

class HomeTab extends StatefulWidget {
  const HomeTab({super.key, required this.api});
  final ApiClient api;
  @override
  State<HomeTab> createState() => _HomeTabState();
}

class _HomeTabState extends State<HomeTab> {
  Map<String, dynamic>? data;
  String? error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    try {
      final res = await widget.api.get<Map<String, dynamic>>('/dashboard');
      setState(() => data = res);
    } catch (e) {
      setState(() => error = e.toString());
    }
  }

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          padding: const EdgeInsets.all(20),
          children: [
            Image.asset('assets/branding/logo.png', height: 48, alignment: Alignment.centerLeft),
            const SizedBox(height: 8),
            const Text('Panel', style: TextStyle(fontSize: 28, fontWeight: FontWeight.w700)),
            const Text('Datos sincronizados, no consultas en vivo.', style: TextStyle(color: VyraidTheme.muted)),
            const SizedBox(height: 16),
            if (error != null) Text(error!, style: const TextStyle(color: Colors.orangeAccent)),
            if (data == null && error == null) const Center(child: CircularProgressIndicator()),
            if (data != null) ...[
              ...((data!['connectedAccounts'] as List?) ?? []).map((card) {
                final account = card['account'] as Map;
                return Card(
                  child: ListTile(
                    title: Text('${account['gameName']}'),
                    subtitle: Text('${account['displayName'] ?? account['externalId']}\nSync: ${account['lastSyncedAt'] ?? 'nunca'}'),
                    isThreeLine: true,
                    trailing: Text('${account['status']}'),
                  ),
                );
              }),
              if (((data!['connectedAccounts'] as List?) ?? []).isEmpty)
                const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('Sin cuentas vinculadas.'))),
              const SizedBox(height: 8),
              const Text('Últimas partidas', style: TextStyle(fontWeight: FontWeight.w700)),
              ...((data!['recentMatches'] as List?) ?? []).take(5).map((m) => ListTile(
                    title: Text('${m['result'] ?? 'N/A'} · ${m['mode'] ?? ''}'),
                    subtitle: Text('${m['startedAt'] ?? ''}'),
                  )),
              const SizedBox(height: 8),
              const Text('Desafíos activos', style: TextStyle(fontWeight: FontWeight.w700)),
              ...((data!['pendingChallenges'] as List?) ?? []).take(6).map((c) => ListTile(
                    title: Text('${c['name']}'),
                    subtitle: Text('${c['progress']} / ${c['objective']}'),
                  )),
            ],
          ],
        ),
      ),
    );
  }
}
