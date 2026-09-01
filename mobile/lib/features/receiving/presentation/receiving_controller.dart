import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/providers.dart';
import '../data/receiving_repository.dart';
import '../domain/purchase_order.dart';

final receivingRepositoryProvider = Provider<ReceivingRepository>((ref) {
  return ReceivingRepository(apiClient: ref.watch(apiClientProvider));
});

final subinventoriesProvider = FutureProvider<List<Subinventory>>((ref) {
  return ref.watch(receivingRepositoryProvider).listSubinventories();
});

final locatorsProvider = FutureProvider<List<StockLocator>>((ref) {
  return ref.watch(receivingRepositoryProvider).listLocators();
});

class ReceivingController extends AsyncNotifier<List<PurchaseOrder>> {
  @override
  Future<List<PurchaseOrder>> build() {
    return ref.watch(receivingRepositoryProvider).listOpenPurchaseOrders();
  }

  Future<void> refresh() async {
    state = const AsyncLoading();
    state = await AsyncValue.guard(
      () => ref.read(receivingRepositoryProvider).listOpenPurchaseOrders(),
    );
  }

  Future<void> postReceipt({
    required int purchaseOrderId,
    required int poLineId,
    required String quantityReceived,
    required int subinventoryId,
    required int locatorId,
  }) async {
    await ref.read(receivingRepositoryProvider).postReceipt(
          purchaseOrderId: purchaseOrderId,
          poLineId: poLineId,
          quantityReceived: quantityReceived,
          subinventoryId: subinventoryId,
          locatorId: locatorId,
        );
    await refresh();
  }
}

final receivingControllerProvider =
    AsyncNotifierProvider<ReceivingController, List<PurchaseOrder>>(
  ReceivingController.new,
);
