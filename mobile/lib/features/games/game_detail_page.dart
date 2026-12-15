import 'package:material_ui/material_ui.dart';
import '../../core/api_client.dart';
import '../../theme.dart';

class GameDetailPage extends StatefulWidget {
  const GameDetailPage({super.key, required this.api, required this.gameId});
  final ApiClient api;
  final String gameId;
  @override
  State<GameDetailPage> createState() => _GameDetailPageState();
}

class _GameDetailPageState extends State<GameDetailPage> {
  Map? game;
  Map? account;
  Map? profile;
  String? message;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final g = await widget.api.get<Map<String, dynamic>>('/games/${widget.gameId}');
    final accounts = await widget.api.get<List>('/connected-accounts');
    final acc = accounts.cast<Map>().where((a) => a['gameId'] == widget.gameId).firstOrNull;
    Map? p;
    if (acc != null) {
      try { p = await widget.api.get<Map<String, dynamic>>('/profiles/${acc['id']}'); } catch (_) {}
    }
    setState(() { game = g; account = acc; profile = p; });
  }

  Future<void> sync() async {
    if (account == null) return;
    try {
      final res = await widget.api.post<Map>('/sync/${account!['id']}');
      setState(() => message = 'Sincronización ${res['status']}');
      await _load();
    } catch (e) {
      setState(() => message = e.toString());
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text(game?['name'] ?? 'Perfil')),
      body: game == null
          ? const Center(child: CircularProgressIndicator())
          : ListView(
              padding: const EdgeInsets.all(20),
              children: [
                Text('${game!['status']}', style: const TextStyle(color: VyraidTheme.cyan, fontWeight: FontWeight.w700)),
                const SizedBox(height: 8),
                Text('${game!['statusReason']}', style: const TextStyle(color: VyraidTheme.muted)),
                if (message != null) Padding(padding: const EdgeInsets.only(top: 8), child: Text(message!)),
                const SizedBox(height: 16),
                if (account == null)
                  const Text('No hay cuenta vinculada. Ve a Ajustes.')
                else ...[
                  Text(account!['displayName'] ?? '', style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w700)),
                  Text('ID ${account!['externalId']} · ${account!['platform']}'),
                  Text('Última sync: ${account!['lastSyncedAt'] ?? 'nunca'}', style: const TextStyle(color: VyraidTheme.muted)),
                  const SizedBox(height: 12),
                  FilledButton(onPressed: game!['configured'] == true ? sync : null, child: const Text('Sincronizar')),
                  if (profile?['normalizedPayload']?['characters'] is List)
                    ...List.from(profile!['normalizedPayload']['characters']).map((c) => ListTile(
                          title: Text('${c['className']}'),
                          trailing: Text('${c['light']}'),
                        )),
                ],
              ],
            ),
    );
  }
}
