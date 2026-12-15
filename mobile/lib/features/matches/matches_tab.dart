import 'package:material_ui/material_ui.dart';
import '../../core/api_client.dart';
import '../../theme.dart';

class MatchesTab extends StatefulWidget {
  const MatchesTab({super.key, required this.api});
  final ApiClient api;
  @override
  State<MatchesTab> createState() => _MatchesTabState();
}

class _MatchesTabState extends State<MatchesTab> {
  List accounts = [];
  List items = [];
  String? accountId;
  int page = 0;

  @override
  void initState() {
    super.initState();
    widget.api.get<List>('/connected-accounts').then((a) {
      setState(() {
        accounts = a;
        if (a.isNotEmpty) accountId = a.first['id'];
      });
      load();
    });
  }

  Future<void> load() async {
    if (accountId == null) return;
    final res = await widget.api.get<Map>('/matches/$accountId', query: {'page': page, 'size': 20});
    setState(() => items = (res['items'] as List?) ?? []);
  }

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: Column(
        children: [
          const Padding(
            padding: EdgeInsets.fromLTRB(20, 20, 20, 8),
            child: Align(alignment: Alignment.centerLeft, child: Text('Historial', style: TextStyle(fontSize: 28, fontWeight: FontWeight.w700))),
          ),
          if (accounts.isNotEmpty)
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 20),
              child: DropdownButton<String>(
                isExpanded: true,
                value: accountId,
                items: accounts.map((a) => DropdownMenuItem(value: a['id'] as String, child: Text('${a['gameName']}'))).toList(),
                onChanged: (v) { setState(() => accountId = v); load(); },
              ),
            ),
          Expanded(
            child: items.isEmpty
                ? const Center(child: Text('Sin partidas sincronizadas.', style: TextStyle(color: VyraidTheme.muted)))
                : ListView.builder(
                    itemCount: items.length,
                    itemBuilder: (_, i) {
                      final m = items[i];
                      return ListTile(
                        title: Text('${m['result'] ?? 'N/A'} · ${m['mode'] ?? ''}'),
                        subtitle: Text('${m['startedAt'] ?? ''}  ${m['durationSeconds'] != null ? '${m['durationSeconds']}s' : ''}'),
                      );
                    },
                  ),
          ),
        ],
      ),
    );
  }
}
