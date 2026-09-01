import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_exception.dart';
import '../domain/purchase_order.dart';
import 'receiving_controller.dart';

class ReceivingScreen extends ConsumerWidget {
  const ReceivingScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final posAsync = ref.watch(receivingControllerProvider);

    return RefreshIndicator(
      onRefresh: () => ref.read(receivingControllerProvider.notifier).refresh(),
      child: posAsync.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (err, _) => ListView(
          children: [
            Padding(
              padding: const EdgeInsets.all(24),
              child: Text(err is ApiException ? err.message : 'Failed to load purchase orders.'),
            ),
          ],
        ),
        data: (pos) => pos.isEmpty
            ? ListView(
                children: const [
                  Padding(
                    padding: EdgeInsets.all(32),
                    child: Text('No open purchase orders to receive.', textAlign: TextAlign.center),
                  ),
                ],
              )
            : ListView.separated(
                padding: const EdgeInsets.all(12),
                itemCount: pos.length,
                separatorBuilder: (_, __) => const SizedBox(height: 8),
                itemBuilder: (context, index) => _PoCard(po: pos[index]),
              ),
      ),
    );
  }
}

class _PoCard extends StatelessWidget {
  final PurchaseOrder po;
  const _PoCard({required this.po});

  @override
  Widget build(BuildContext context) {
    return Card(
      child: ExpansionTile(
        title: Text(po.poNumber, style: const TextStyle(fontWeight: FontWeight.bold)),
        subtitle: Text('${po.supplierName} · ${po.warehouseCode} · ${po.status}'),
        children: po.lines
            .map(
              (line) => ListTile(
                title: Text('${line.itemCode} (line ${line.lineNumber})'),
                subtitle: Text(
                  'Ordered ${line.orderedQuantity} · Received ${line.receivedQuantity} · Remaining ${line.remaining}',
                ),
                trailing: line.remaining > 0
                    ? FilledButton(
                        onPressed: () => _openReceiptDialog(context, po, line),
                        child: const Text('Receive'),
                      )
                    : const Icon(Icons.check_circle, color: Colors.green),
              ),
            )
            .toList(),
      ),
    );
  }

  void _openReceiptDialog(BuildContext context, PurchaseOrder po, PoLine line) {
    showDialog(
      context: context,
      builder: (_) => _ReceiptDialog(po: po, line: line),
    );
  }
}

class _ReceiptDialog extends ConsumerStatefulWidget {
  final PurchaseOrder po;
  final PoLine line;
  const _ReceiptDialog({required this.po, required this.line});

  @override
  ConsumerState<_ReceiptDialog> createState() => _ReceiptDialogState();
}

class _ReceiptDialogState extends ConsumerState<_ReceiptDialog> {
  final _qtyController = TextEditingController();
  int? _subinventoryId;
  int? _locatorId;
  bool _submitting = false;
  String? _error;

  @override
  Widget build(BuildContext context) {
    final subinventoriesAsync = ref.watch(subinventoriesProvider);
    final locatorsAsync = ref.watch(locatorsProvider);

    return AlertDialog(
      title: Text('Receive ${widget.line.itemCode}'),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Text('Remaining: ${widget.line.remaining} ${widget.line.uomCode}'),
            const SizedBox(height: 12),
            TextField(
              controller: _qtyController,
              decoration: const InputDecoration(labelText: 'Quantity received'),
              keyboardType: const TextInputType.numberWithOptions(decimal: true),
            ),
            const SizedBox(height: 12),
            subinventoriesAsync.when(
              loading: () => const LinearProgressIndicator(),
              error: (_, __) => const Text('Failed to load subinventories'),
              data: (subs) => DropdownButtonFormField<int>(
                value: _subinventoryId,
                decoration: const InputDecoration(labelText: 'Subinventory'),
                items: subs
                    .map((s) => DropdownMenuItem(value: s.id, child: Text(s.name)))
                    .toList(),
                onChanged: (v) => setState(() => _subinventoryId = v),
              ),
            ),
            const SizedBox(height: 12),
            locatorsAsync.when(
              loading: () => const LinearProgressIndicator(),
              error: (_, __) => const Text('Failed to load locators'),
              data: (locs) => DropdownButtonFormField<int>(
                value: _locatorId,
                decoration: const InputDecoration(labelText: 'Locator'),
                items: locs
                    .where((l) => _subinventoryId == null || l.subinventoryId == _subinventoryId)
                    .map((l) => DropdownMenuItem(value: l.id, child: Text(l.locatorCode)))
                    .toList(),
                onChanged: (v) => setState(() => _locatorId = v),
              ),
            ),
            if (_error != null)
              Padding(
                padding: const EdgeInsets.only(top: 12),
                child: Text(_error!, style: TextStyle(color: Colors.red.shade700)),
              ),
          ],
        ),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(context).pop(),
          child: const Text('Cancel'),
        ),
        FilledButton(
          onPressed: _submitting ? null : _submit,
          child: _submitting
              ? const SizedBox(height: 16, width: 16, child: CircularProgressIndicator(strokeWidth: 2))
              : const Text('Post receipt'),
        ),
      ],
    );
  }

  Future<void> _submit() async {
    final qty = _qtyController.text.trim();
    if (qty.isEmpty || _subinventoryId == null || _locatorId == null) {
      setState(() => _error = 'Quantity, subinventory and locator are all required.');
      return;
    }
    setState(() {
      _submitting = true;
      _error = null;
    });
    try {
      await ref.read(receivingControllerProvider.notifier).postReceipt(
            purchaseOrderId: widget.po.id,
            poLineId: widget.line.id,
            quantityReceived: qty,
            subinventoryId: _subinventoryId!,
            locatorId: _locatorId!,
          );
      if (mounted) Navigator.of(context).pop();
    } catch (e) {
      // A 409 here is the real over-receipt guard rejecting the post - the
      // backend re-checked the remaining balance atomically and it wasn't
      // enough, even if this dialog's "remaining" figure looked fine a
      // moment ago (e.g. another device just received against the same line).
      setState(() => _error = e is ApiException ? e.message : 'Failed to post receipt.');
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }
}
