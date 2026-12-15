import 'package:material_ui/material_ui.dart';
import '../../core/api_client.dart';
import '../../theme.dart';
import 'game_detail_page.dart';

class GamesTab extends StatefulWidget {
  const GamesTab({super.key, required this.api});
  final ApiClient api;
  @override
  State<GamesTab> createState() => _GamesTabState();
}

class _GamesTabState extends State<GamesTab> {
  List games = [];
  String? error;

  @override
  void initState() {
    super.initState();
    widget.api.get<List>('/games').then((v) => setState(() => games = v)).catchError((e) => setState(() => error = e.toString()));
  }

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          const Text('Mis videojuegos', style: TextStyle(fontSize: 28, fontWeight: FontWeight.w700)),
          const Text('El estado refleja credenciales y aprobación reales.', style: TextStyle(color: VyraidTheme.muted)),
          if (error != null) Text(error!),
          const SizedBox(height: 12),
          ...games.map((g) => Card(
                child: ListTile(
                  title: Text(g['name']),
                  subtitle: Text('${g['status']}\n${g['statusReason']}'),
                  isThreeLine: true,
                  onTap: () => Navigator.of(context).push(MaterialPageRoute(
                    builder: (_) => GameDetailPage(api: widget.api, gameId: g['id']),
                  )),
                ),
              )),
        ],
      ),
    );
  }
}
