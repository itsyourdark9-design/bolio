import 'package:firebase_core/firebase_core.dart';
import 'package:flutter/material.dart';
import 'package:hive_flutter/hive_flutter.dart';
import 'models/chat_models.dart';
import 'screens/auth_screen.dart';
import 'screens/home_shell.dart';
import 'services/notification_service.dart';
import 'theme/app_theme.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await Hive.initFlutter();
  await Hive.openBox('bolio_cache');

  // Initialize Firebase once google-services.json / GoogleService-Info.plist are added.
  try {
    await Firebase.initializeApp();
    await NotificationService().init();
  } catch (e) {
    debugPrint('Firebase not yet configured: $e');
  }

  runApp(const BolioApp());
}

class BolioApp extends StatefulWidget {
  const BolioApp({super.key});

  @override
  State<BolioApp> createState() => _BolioAppState();
}

class _BolioAppState extends State<BolioApp> {
  ThemeMode _themeMode = ThemeMode.dark;
  BolioUser? _user;

  void _toggleTheme() {
    setState(() {
      _themeMode =
          _themeMode == ThemeMode.dark ? ThemeMode.light : ThemeMode.dark;
    });
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Bolio',
      debugShowCheckedModeBanner: false,
      themeMode: _themeMode,
      theme: BolioTheme.light(),
      darkTheme: BolioTheme.dark(),
      home: _user == null
          ? AuthScreen(
              onAuthenticated: (user) => setState(() => _user = user),
            )
          : HomeShell(
              user: _user!,
              isDark: _themeMode == ThemeMode.dark,
              onToggleTheme: _toggleTheme,
              onSignOut: () => setState(() => _user = null),
            ),
    );
  }
}
