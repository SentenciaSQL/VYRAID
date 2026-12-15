import 'package:material_ui/material_ui.dart';
import '../../core/api_client.dart';
import '../../theme.dart';

class InventoryTab extends StatefulWidget {
  const InventoryTab({super.key, required this.api});
  final ApiClient api;
  @override
  State<InventoryTab> createState() => _InventoryTabState();
}

class _InventoryTabState extends State<InventoryTab> {
  List accounts = [];
  List items = [];
  String? accountId;
  String query = '';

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
    final res = await widget.api.get<List>('/inventory/$accountId', query: {'q': query});
    setState(() => items = res);
  }

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: Column(
        children: [
          const Padding(
            padding: EdgeInsets.fromLTRB(20, 20, 20, 8),
            child: Align(alignment: Alignment.centerLeft, child: Text('Inventario', style: TextStyle(fontSize: 28, fontWeight: FontWeight.w700))),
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
          Padding(
            padding: const EdgeInsets.all(20),
            child: TextField(
              decoration: const InputDecoration(hintText: 'Buscar'),
              onChanged: (v) { query = v; load(); },
            ),
          ),
          Expanded(
            child: items.isEmpty
                ? const Center(child: Text('Sin objetos sincronizados.', style: TextStyle(color: VyraidTheme.muted)))
                : ListView.builder(
                    itemCount: items.length,
                    itemBuilder: (_, i) {
                      final item = items[i];
                      return ListTile(
                        leading: item['iconUrl'] != null ? Image.network(item['iconUrl'], width: 40, height: 40, errorBuilder: (_, _, _) => const Icon(Icons.inventory_2)) : const Icon(Icons.inventory_2),
                        title: Text(item['name'] ?? 'Objeto'),
                        subtitle: Text('${item['rarity'] ?? ''} · ${item['location'] ?? ''}'),
                        trailing: item['equipped'] == true ? const Text('EQ') : null,
                      );
                    },
                  ),
          ),
        ],
      ),
    );
  }
}
