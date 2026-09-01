import '../../../core/api/api_client.dart';
import '../domain/onhand_summary.dart';

class InventoryRepository {
  final ApiClient apiClient;

  InventoryRepository({required this.apiClient});

  Future<List<OnhandSummary>> onhandSummary() async {
    final response = await apiClient.get('/api/reports/onhand') as List;
    return response.map((e) => OnhandSummary.fromJson(e as Map<String, dynamic>)).toList();
  }
}
