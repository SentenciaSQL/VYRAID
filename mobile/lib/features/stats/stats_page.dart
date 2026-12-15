import 'package:material_ui/material_ui.dart';
import '../../core/api_client.dart';

class StatsPage extends StatefulWidget {
  const StatsPage({super.key, required this.api});
  final ApiClient api;
  @override
  State<StatsPage> createState() => _StatsPageState();
}

class _StatsPageState extends State<StatsPage> {
  List accounts = [];
  List stats = [];
  String? accountId;

  @override
  void initState() {
    super.initState();
    widget.api.get<List>('/connected-accounts').then((a) async {
      setState(() {
        accounts = a;
        if (a.isNotEmpty) accountId = a.first['id'];
      });
      if (accountId != null) {
        final s = await widget.api.get<List>('/statistics/$accountId');
        setState(() => stats = s);
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Estadísticas')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          if (accounts.isNotEmpty)
            DropdownButton<String>(
              isExpanded: true,
              value: accountId,
              items: accounts.map((a) => DropdownMenuItem(value: a['id'] as String, child: Text('${a['gameName']}'))).toList(),
              onChanged: (v) async {
                setState(() => accountId = v);
                final s = await widget.api.get<List>('/statistics/$v');
                setState(() => stats = s);
              },
            ),
          ...stats.map((s) => Card(
                child: Padding(
                  padding: const EdgeInsets.all(12),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('${s['mode']} · ${s['snapshotAt']}', style: const TextStyle(fontWeight: FontWeight.w700)),
                      ...(((s['metrics'] as List?) ?? []).map((m) => ListTile(
                            dense: true,
                            title: Text('${m['label']}'),
                            trailing: Text('${m['value']}'),
                          ))),
                    ],
                  ),
                ),
              )),
          if (stats.isEmpty) const Padding(padding: EdgeInsets.all(24), child: Text('Sincroniza para ver métricas reales.')),
        ],
      ),
    );
  }
}
