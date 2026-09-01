import '../../../core/api/api_client.dart';
import '../domain/purchase_requisition.dart';

class ApprovalsRepository {
  final ApiClient apiClient;

  ApprovalsRepository({required this.apiClient});

  Future<List<PurchaseRequisition>> listPendingApproval() async {
    final response =
        await apiClient.get('/api/purchase-requisitions?status=PENDING_APPROVAL') as List;
    return response
        .map((e) => PurchaseRequisition.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<PurchaseRequisition> approve(int prId) async {
    final response =
        await apiClient.post('/api/purchase-requisitions/$prId/approve') as Map<String, dynamic>;
    return PurchaseRequisition.fromJson(response);
  }

  Future<PurchaseRequisition> reject(int prId, String reason) async {
    final response = await apiClient.post(
      '/api/purchase-requisitions/$prId/reject',
      body: {'reason': reason},
    ) as Map<String, dynamic>;
    return PurchaseRequisition.fromJson(response);
  }
}
