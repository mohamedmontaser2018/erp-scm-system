import 'package:flutter/material.dart';

/// Placeholder: PR *creation* on mobile was deliberately scoped out of this
/// build (see the project README) - the mobile feature set here is
/// authentication + approvals + receiving, matching field-worker use cases
/// (approve on the go, receive goods at the dock). Raising a new requisition
/// is a desk-bound workflow better served by the Next.js web app, which
/// already implements it (features/procurement/PrCreateForm). This folder
/// exists to keep the feature-based `lib/features/*` layout matching the
/// full module breakdown the project's architecture documents.
class PurchasingPlaceholderScreen extends StatelessWidget {
  const PurchasingPlaceholderScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(32),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Icon(Icons.shopping_cart_outlined, size: 48, color: Colors.grey),
            const SizedBox(height: 12),
            Text(
              'Requisition creation is available on the ERP SCM web app.',
              textAlign: TextAlign.center,
              style: Theme.of(context).textTheme.bodyMedium,
            ),
          ],
        ),
      ),
    );
  }
}
