import '../../../core/api/api_client.dart';
import '../domain/purchase_order.dart';

class ReceivingRepository {
  final ApiClient apiClient;

  ReceivingRepository({required this.apiClient});

  Future<List<PurchaseOrder>> listOpenPurchaseOrders() async {
    final response = await apiClient.get('/api/purchase-orders') as List;
    return response
        .map((e) => PurchaseOrder.fromJson(e as Map<String, dynamic>))
        .where((po) => po.status != 'CLOSED')
        .toList();
  }

  Future<List<Subinventory>> listSubinventories() async {
    final response = await apiClient.get('/api/master-data/subinventories') as List;
    return response.map((e) => Subinventory.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<List<StockLocator>> listLocators() async {
    final response = await apiClient.get('/api/master-data/locators') as List;
    return response.map((e) => StockLocator.fromJson(e as Map<String, dynamic>)).toList();
  }

  /// Posts a receipt for one PO line. On success, the backend has already:
  /// atomically incremented received_quantity (guarded against over-receipt),
  /// written the receipt_lines + inventory_transactions rows, and upserted
  /// onhand_quantities - all in one transaction. A rejected over-receipt
  /// surfaces here as an ApiException with statusCode 409.
  Future<void> postReceipt({
    required int purchaseOrderId,
    required int poLineId,
    required String quantityReceived,
    required int subinventoryId,
    required int locatorId,
  }) {
    return apiClient.post(
      '/api/receipts',
      body: {
        'purchaseOrderId': purchaseOrderId,
        'lines': [
          {
            'poLineId': poLineId,
            'quantityReceived': quantityReceived,
            'subinventoryId': subinventoryId,
            'locatorId': locatorId,
          }
        ],
      },
    );
  }
}
