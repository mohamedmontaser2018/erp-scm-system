import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'package:mobile/core/api/api_client.dart';
import 'package:mobile/core/api/providers.dart';
import 'package:mobile/features/approvals/presentation/approvals_screen.dart';

import '../support/mock_api.dart';

final _pendingPr = {
  'id': 42,
  'prNumber': 'PR-000042',
  'requesterId': 2,
  'requesterUsername': 'rrequester',
  'justification': 'new laptops',
  'totalAmount': '2000.00',
  'status': 'PENDING_APPROVAL',
  'approvedById': null,
  'approvedAt': null,
  'rejectionReason': null,
  'version': 0,
  'lines': [
    {
      'id': 1,
      'lineNumber': 1,
      'itemId': 1,
      'itemCode': 'ITEM-LAPTOP',
      'quantity': '2.0000',
      'uomCode': 'EA',
      'unitPrice': '1000.00',
      'lineAmount': '2000.00',
    }
  ],
};

void main() {
  setUp(() {
    // Pre-seed a signed-in session so ApprovalsController's repository call
    // carries an Authorization header, matching a real logged-in manager.
    SharedPreferences.setMockInitialValues({
      'erp_scm_access_token': 'fake-token',
      'erp_scm_username': 'mmanager',
      'erp_scm_permissions': ['PR_APPROVE', 'PR_VIEW'],
    });
  });

  testWidgets('renders a pending requisition with its lines and total', (tester) async {
    final client = buildMockHttpClient({
      'GET /api/purchase-requisitions': [_pendingPr],
    });

    await tester.pumpWidget(
      ProviderScope(
        overrides: [apiClientProvider.overrideWithValue(ApiClient(httpClient: client))],
        child: const MaterialApp(home: Scaffold(body: ApprovalsScreen())),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('PR-000042'), findsOneWidget);
    expect(find.textContaining('rrequester'), findsOneWidget);
    expect(find.textContaining('ITEM-LAPTOP'), findsOneWidget);
    expect(find.widgetWithText(FilledButton, 'Approve'), findsOneWidget);
    expect(find.widgetWithText(TextButton, 'Reject'), findsOneWidget);
  });

  testWidgets('shows an empty state when nothing is pending', (tester) async {
    final client = buildMockHttpClient({
      'GET /api/purchase-requisitions': [],
    });

    await tester.pumpWidget(
      ProviderScope(
        overrides: [apiClientProvider.overrideWithValue(ApiClient(httpClient: client))],
        child: const MaterialApp(home: Scaffold(body: ApprovalsScreen())),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('No requisitions are waiting on your approval.'), findsOneWidget);
  });

  testWidgets('approve failure surfaces the backend rejection reason', (tester) async {
    final client = buildMockHttpClient(
      {
        'GET /api/purchase-requisitions': [_pendingPr],
        'POST /api/purchase-requisitions/42/approve': {
          'status': 403,
          'error': 'APPROVAL_LIMIT_EXCEEDED',
          'message': "PR total 2000.00 exceeds mmanager's approval limit of 500.00",
        },
      },
      statusOverrides: {'POST /api/purchase-requisitions/42/approve': 403},
    );

    await tester.pumpWidget(
      ProviderScope(
        overrides: [apiClientProvider.overrideWithValue(ApiClient(httpClient: client))],
        child: const MaterialApp(home: Scaffold(body: ApprovalsScreen())),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.widgetWithText(FilledButton, 'Approve'));
    await tester.pumpAndSettle();

    expect(find.textContaining('exceeds'), findsOneWidget);
  });
}
