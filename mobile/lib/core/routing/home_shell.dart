import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../features/approvals/presentation/approvals_screen.dart';
import '../../features/inventory/presentation/inventory_screen.dart';
import '../../features/profile/presentation/profile_screen.dart';
import '../../features/receiving/presentation/receiving_screen.dart';

/// Bottom-nav shell for the signed-in app. Tabs map 1:1 to this build's
/// mobile feature scope: Approvals, Receiving, Inventory (read-only), Profile.
class HomeShell extends ConsumerStatefulWidget {
  const HomeShell({super.key});

  @override
  ConsumerState<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends ConsumerState<HomeShell> {
  int _index = 0;

  static const _titles = ['My Approvals', 'Receiving', 'Inventory', 'Profile'];

  static const _screens = [
    ApprovalsScreen(),
    ReceivingScreen(),
    InventoryScreen(),
    ProfileScreen(),
  ];

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text(_titles[_index])),
      body: IndexedStack(index: _index, children: _screens),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _index,
        onDestinationSelected: (i) => setState(() => _index = i),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.approval_outlined), label: 'Approvals'),
          NavigationDestination(icon: Icon(Icons.inventory_2_outlined), label: 'Receiving'),
          NavigationDestination(icon: Icon(Icons.warehouse_outlined), label: 'Inventory'),
          NavigationDestination(icon: Icon(Icons.person_outline), label: 'Profile'),
        ],
      ),
    );
  }
}
