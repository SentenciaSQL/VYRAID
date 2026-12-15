import 'package:material_ui/material_ui.dart';
import '../../core/session.dart';
import '../../theme.dart';

class OnboardingPage extends StatefulWidget {
  const OnboardingPage({super.key, required this.session});
  final Session session;

  @override
  State<OnboardingPage> createState() => _OnboardingPageState();
}

class _OnboardingPageState extends State<OnboardingPage> {
  final controller = PageController();
  int index = 0;

  final pages = const [
    ('Conecta tus juegos', 'Vincula cuentas oficiales. Destiny 2 usa OAuth de Bungie, no scraping.'),
    ('Datos reales', 'Las estadísticas salen de APIs autorizadas y de la última sincronización.'),
    ('Transparencia', 'Si una integración no está configurada o aprobada, VYRAID lo dice claramente.'),
  ];

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            children: [
              const SizedBox(height: 12),
              Image.asset('assets/branding/logo.png', height: 92),
              const SizedBox(height: 24),
              Expanded(
                child: PageView.builder(
                  controller: controller,
                  onPageChanged: (i) => setState(() => index = i),
                  itemCount: pages.length,
                  itemBuilder: (_, i) => Column(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      Text(pages[i].$1, style: const TextStyle(fontSize: 28, fontWeight: FontWeight.w700)),
                      const SizedBox(height: 12),
                      Text(pages[i].$2, textAlign: TextAlign.center, style: const TextStyle(color: VyraidTheme.muted, height: 1.4)),
                    ],
                  ),
                ),
              ),
              Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: List.generate(pages.length, (i) => Container(
                  width: i == index ? 18 : 8,
                  height: 8,
                  margin: const EdgeInsets.all(4),
                  decoration: BoxDecoration(
                    color: i == index ? VyraidTheme.cyan : VyraidTheme.muted,
                    borderRadius: BorderRadius.circular(8),
                  ),
                )),
              ),
              const SizedBox(height: 20),
              FilledButton(
                onPressed: () async {
                  if (index < pages.length - 1) {
                    controller.nextPage(duration: const Duration(milliseconds: 280), curve: Curves.easeOut);
                  } else {
                    await widget.session.completeOnboarding();
                  }
                },
                child: Text(index == pages.length - 1 ? 'Empezar' : 'Siguiente'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
