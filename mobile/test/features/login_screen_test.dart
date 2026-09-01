import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'package:mobile/core/api/api_client.dart';
import 'package:mobile/core/api/providers.dart';
import 'package:mobile/core/routing/auth_gate.dart';

import '../support/mock_api.dart';

void main() {
  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  testWidgets('shows the login form when signed out', (tester) async {
    final client = buildMockHttpClient({});

    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
        ],
        child: const MaterialApp(home: AuthGate()),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('ERP SCM'), findsOneWidget);
    expect(find.widgetWithText(TextField, 'Username'), findsOneWidget);
    expect(find.widgetWithText(TextField, 'Password'), findsOneWidget);
    expect(find.widgetWithText(FilledButton, 'Sign in'), findsOneWidget);
  });

  testWidgets('shows the backend error message on failed login', (tester) async {
    final client = buildMockHttpClient(
      {
        'POST /api/auth/login': {
          'status': 401,
          'error': 'BAD_CREDENTIALS',
          'message': 'Invalid username or password.',
        },
      },
      statusOverrides: {'POST /api/auth/login': 401},
    );

    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
        ],
        child: const MaterialApp(home: AuthGate()),
      ),
    );
    await tester.pumpAndSettle();

    await tester.enterText(find.widgetWithText(TextField, 'Username'), 'wclerk');
    await tester.enterText(find.widgetWithText(TextField, 'Password'), 'wrong-password');
    await tester.tap(find.widgetWithText(FilledButton, 'Sign in'));
    await tester.pumpAndSettle();

    expect(find.text('Invalid username or password.'), findsOneWidget);
  });

  testWidgets('navigates to the home shell after a successful login', (tester) async {
    final client = buildMockHttpClient({
      'POST /api/auth/login': {
        'accessToken': 'fake-access-token',
        'refreshToken': 'fake-refresh-token',
        'tokenType': 'Bearer',
        'username': 'wclerk',
        'permissions': ['RECEIPT_CREATE', 'RECEIPT_VIEW', 'PO_VIEW', 'INVENTORY_VIEW'],
      },
      'GET /api/purchase-orders': [],
      'GET /api/purchase-requisitions': [],
      'GET /api/reports/onhand': [],
    });

    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          apiClientProvider.overrideWithValue(ApiClient(httpClient: client)),
        ],
        child: const MaterialApp(home: AuthGate()),
      ),
    );
    await tester.pumpAndSettle();

    await tester.enterText(find.widgetWithText(TextField, 'Username'), 'wclerk');
    await tester.enterText(find.widgetWithText(TextField, 'Password'), 'Password123!');
    await tester.tap(find.widgetWithText(FilledButton, 'Sign in'));
    await tester.pumpAndSettle();

    // Signed in -> the bottom-nav shell with the four scoped feature tabs.
    expect(find.text('My Approvals'), findsOneWidget);
    expect(find.byIcon(Icons.approval_outlined), findsOneWidget);
    expect(find.byIcon(Icons.inventory_2_outlined), findsOneWidget);
  });
}
