import 'package:material_ui/material_ui.dart';
import 'package:url_launcher/url_launcher.dart';
import '../../core/api_client.dart';
import '../../core/session.dart';
import '../../theme.dart';
import '../compare/compare_page.dart';
import '../stats/stats_page.dart';

class SettingsTab extends StatefulWidget {
  const SettingsTab({super.key, required this.api, required this.session});
  final ApiClient api;
  final Session session;
  @override
  State<SettingsTab> createState() => _SettingsTabState();
}

class _SettingsTabState extends State<SettingsTab> {
  List games = [];
  List accounts = [];
  final steam = TextEditingController();
  final riot = TextEditingController();
  String? message;

  @override
  void initState() {
    super.initState();
    reload();
  }

  Future<void> reload() async {
    final g = await widget.api.get<List>('/games');
    final a = await widget.api.get<List>('/connected-accounts');
    setState(() { games = g; accounts = a; });
  }

  Future<void> start(String gameId) async {
    try {
      final res = await widget.api.post<Map>('/connected-accounts/$gameId/link');
      final url = res['authorizationUrl']?.toString();
      if (url != null) {
        await launchUrl(Uri.parse(url), mode: LaunchMode.externalApplication);
      } else {
        setState(() => message = res['status']?.toString());
      }
    } catch (e) {
      setState(() => message = e.toString());
    }
  }

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          const Text('Ajustes', style: TextStyle(fontSize: 28, fontWeight: FontWeight.w700)),
          Text(widget.session.displayName ?? '', style: const TextStyle(color: VyraidTheme.muted)),
          if (message != null) Padding(padding: const EdgeInsets.only(top: 8), child: Text(message!)),
          const SizedBox(height: 12),
          ListTile(
            title: const Text('Estadísticas'),
            trailing: const Icon(Icons.chevron_right),
            onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => StatsPage(api: widget.api))),
          ),
          ListTile(
            title: const Text('Comparar jugadores'),
            trailing: const Icon(Icons.chevron_right),
            onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => ComparePage(api: widget.api))),
          ),
          const Divider(),
          ...games.map((g) => Card(
                child: Padding(
                  padding: const EdgeInsets.all(12),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(g['name'], style: const TextStyle(fontWeight: FontWeight.w700)),
                      Text('${g['status']}', style: const TextStyle(color: VyraidTheme.cyan)),
                      Text('${g['statusReason']}', style: const TextStyle(color: VyraidTheme.muted, fontSize: 12)),
                      const SizedBox(height: 8),
                      if (g['id'] == 'destiny2')
                        FilledButton(onPressed: g['configured'] == true ? () => start('destiny2') : null, child: const Text('Vincular Bungie')),
                      if (g['id'] == 'steam') ...[
                        FilledButton(onPressed: g['configured'] == true ? () => start('steam') : null, child: const Text('Vincular Steam')),
                        TextField(controller: steam, decoration: const InputDecoration(hintText: 'SteamID o vanity')),
                        TextButton(
                          onPressed: g['configured'] == true
                              ? () async {
                                  await widget.api.post('/connected-accounts/steam/public', {'vanityOrSteamId': steam.text});
                                  await reload();
                                }
                              : null,
                          child: const Text('Perfil público'),
                        ),
                      ],
                      if (g['id'] == 'league-of-legends') ...[
                        TextField(controller: riot, decoration: const InputDecoration(hintText: 'Nombre#TAG')),
                        TextButton(
                          onPressed: g['configured'] == true
                              ? () async {
                                  await widget.api.post('/connected-accounts/league-of-legends', {'riotId': riot.text});
                                  await reload();
                                }
                              : null,
                          child: const Text('Vincular LoL'),
                        ),
                      ],
                    ],
                  ),
                ),
              )),
          const SizedBox(height: 8),
          const Text('Cuentas vinculadas', style: TextStyle(fontWeight: FontWeight.w700)),
          ...accounts.map((a) => ListTile(
                title: Text('${a['gameName']}'),
                subtitle: Text('${a['displayName']}\n${a['lastSyncedAt'] ?? 'sin sync'}'),
                isThreeLine: true,
                trailing: IconButton(
                  icon: const Icon(Icons.sync),
                  onPressed: () async {
                    await widget.api.post('/sync/${a['id']}');
                    await reload();
                  },
                ),
              )),
          const SizedBox(height: 16),
          OutlinedButton(onPressed: widget.session.logout, child: const Text('Cerrar sesión')),
        ],
      ),
    );
  }
}
