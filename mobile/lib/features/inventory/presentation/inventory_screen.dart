import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_exception.dart';
import '../../../core/api/providers.dart';
import '../data/inventory_repository.dart';

final inventoryRepositoryProvider = Provider<InventoryRepository>((ref) {
  return InventoryRepository(apiClient: ref.watch(apiClientProvider));
});

final onhandSummaryProvider = FutureProvider((ref) {
  return ref.watch(inventoryRepositoryProvider).onhandSummary();
});

/// Read-only on-hand view - reuses the same /api/reports/onhand endpoint the
/// web dashboard's inventory report calls. Kept intentionally light: the
/// mobile app's real estate for this build is authentication + approvals +
/// receiving (see README for what was scoped out and why).
class InventoryScreen extends ConsumerWidget {
  const InventoryScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final onhandAsync = ref.watch(onhandSummaryProvider);

    return RefreshIndicator(
      onRefresh: () => ref.refresh(onhandSummaryProvider.future),
      child: onhandAsync.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (err, _) => ListView(
          children: [
            Padding(
              padding: const EdgeInsets.all(24),
              child: Text(err is ApiException ? err.message : 'Failed to load on-hand quantities.'),
            ),
          ],
        ),
        data: (rows) => rows.isEmpty
            ? ListView(
                children: const [
                  Padding(
                    padding: EdgeInsets.all(32),
                    child: Text('No on-hand inventory yet.', textAlign: TextAlign.center),
                  ),
                ],
              )
            : ListView.builder(
                itemCount: rows.length,
                itemBuilder: (context, index) {
                  final row = rows[index];
                  return ListTile(
                    title: Text(row.itemCode),
                    subtitle: Text('${row.warehouseCode} / ${row.subCode} / ${row.locatorCode}'),
                    trailing: Text(row.quantity, style: const TextStyle(fontWeight: FontWeight.bold)),
                  );
                },
              ),
      ),
    );
  }
}
