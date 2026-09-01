/// Mirrors the backend's ErrorResponse shape (com.erpscm.exception.ErrorResponse)
/// so the app can surface the real backend rejection reason (e.g. an
/// over-receipt guard trip, an approval-limit rejection, an optimistic-lock
/// conflict) instead of a generic "something went wrong".
class ApiException implements Exception {
  final int statusCode;
  final String message;
  final String? errorCode;

  ApiException({required this.statusCode, required this.message, this.errorCode});

  @override
  String toString() => message;
}
