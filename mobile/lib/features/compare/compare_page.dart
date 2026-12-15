import 'package:material_ui/material_ui.dart';
import '../../core/api_client.dart';

class ComparePage extends StatefulWidget {
  const ComparePage({super.key, required this.api});
  final ApiClient api;
  @override
  State<ComparePage> createState() => _ComparePageState();
}

class _ComparePageState extends State<ComparePage> {
  List accounts = [];
  String? left;
  final right = TextEditingController();
  Map? result;
  String? error;

  @override
  void initState() {
    super.initState();
    widget.api.get<List>('/connected-accounts').then((a) {
      setState(() {
        accounts = a;
        if (a.isNotEmpty) left = a.first['id'];
      });
    });
  }

  Future<void> compare() async {
    try {
      final res = await widget.api.post<Map>('/comparisons', {
        'leftAccountId': left,
        'rightIdentifier': right.text,
        'mode': 'overall',
      });
      setState(() { result = res; error = null; });
    } catch (e) {
      setState(() => error = e.toString());
    }
  }

  @override
  Widget build(BuildContext context) {
    final metrics = (((result?['result'] as Map?)?['metrics']) as List?) ?? [];
    return Scaffold(
      appBar: AppBar(title: const Text('Comparar')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          if (accounts.isNotEmpty)
            DropdownButton<String>(
              isExpanded: true,
              value: left,
              items: accounts.map((a) => DropdownMenuItem(value: a['id'] as String, child: Text('${a['gameName']} · ${a['displayName']}'))).toList(),
              onChanged: (v) => setState(() => left = v),
            ),
          TextField(controller: right, decoration: const InputDecoration(labelText: 'Otro jugador')),
          const SizedBox(height: 12),
          FilledButton(onPressed: compare, child: const Text('Comparar')),
          if (error != null) Text(error!),
          ...metrics.map((m) => ListTile(title: Text('${m['label']}'), trailing: Text('${m['left']}  vs  ${m['right']}'))),
        ],
      ),
    );
  }
}
