import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/providers.dart';
import '../data/approvals_repository.dart';
import '../domain/purchase_requisition.dart';

final approvalsRepositoryProvider = Provider<ApprovalsRepository>((ref) {
  return ApprovalsRepository(apiClient: ref.watch(apiClientProvider));
});

class ApprovalsController extends AsyncNotifier<List<PurchaseRequisition>> {
  @override
  Future<List<PurchaseRequisition>> build() {
    return ref.watch(approvalsRepositoryProvider).listPendingApproval();
  }

  Future<void> refresh() async {
    state = const AsyncLoading();
    state = await AsyncValue.guard(
      () => ref.read(approvalsRepositoryProvider).listPendingApproval(),
    );
  }

  /// Approves a PR and removes it from the pending list on success. Throws
  /// on failure (e.g. an approval-limit rejection, a 403 for missing
  /// PR_APPROVE, or a 409 if someone else already actioned it) so the
  /// screen can surface the real backend reason.
  Future<void> approve(int prId) async {
    await ref.read(approvalsRepositoryProvider).approve(prId);
    await refresh();
  }

  Future<void> reject(int prId, String reason) async {
    await ref.read(approvalsRepositoryProvider).reject(prId, reason);
    await refresh();
  }
}

final approvalsControllerProvider =
    AsyncNotifierProvider<ApprovalsController, List<PurchaseRequisition>>(
  ApprovalsController.new,
);
