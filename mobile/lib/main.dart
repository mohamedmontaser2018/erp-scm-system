import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'core/routing/auth_gate.dart';
import 'core/theme/app_theme.dart';

void main() {
  runApp(const ProviderScope(child: ErpScmApp()));
}

class ErpScmApp extends StatelessWidget {
  const ErpScmApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'ERP SCM',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light(),
      home: const AuthGate(),
    );
  }
}
