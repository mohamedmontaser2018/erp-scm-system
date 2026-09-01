import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_exception.dart';
import '../domain/purchase_requisition.dart';
import 'approvals_controller.dart';

class ApprovalsScreen extends ConsumerWidget {
  const ApprovalsScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final approvalsAsync = ref.watch(approvalsControllerProvider);

    return RefreshIndicator(
      onRefresh: () => ref.read(approvalsControllerProvider.notifier).refresh(),
      child: approvalsAsync.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (err, _) => _ErrorView(
          message: err is ApiException ? err.message : 'Failed to load approvals.',
        ),
        data: (prs) => prs.isEmpty
            ? ListView(
                children: const [
                  Padding(
                    padding: EdgeInsets.all(32),
                    child: Text(
                      'No requisitions are waiting on your approval.',
                      textAlign: TextAlign.center,
                    ),
                  ),
                ],
              )
            : ListView.separated(
                padding: const EdgeInsets.all(12),
                itemCount: prs.length,
                separatorBuilder: (_, __) => const SizedBox(height: 8),
                itemBuilder: (context, index) => _PrCard(pr: prs[index]),
              ),
      ),
    );
  }
}

class _ErrorView extends StatelessWidget {
  final String message;
  const _ErrorView({required this.message});

  @override
  Widget build(BuildContext context) {
    return ListView(
      children: [Padding(padding: const EdgeInsets.all(24), child: Text(message))],
    );
  }
}

class _PrCard extends ConsumerStatefulWidget {
  final PurchaseRequisition pr;
  const _PrCard({required this.pr});

  @override
  ConsumerState<_PrCard> createState() => _PrCardState();
}

class _PrCardState extends ConsumerState<_PrCard> {
  bool _busy = false;
  String? _actionError;

  Future<void> _approve() async {
    setState(() {
      _busy = true;
      _actionError = null;
    });
    try {
      await ref.read(approvalsControllerProvider.notifier).approve(widget.pr.id);
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Approved ${widget.pr.prNumber}')),
        );
      }
    } catch (e) {
      setState(() => _actionError = e is ApiException ? e.message : 'Approve failed.');
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _reject() async {
    final reason = await showDialog<String>(
      context: context,
      builder: (context) => _RejectDialog(),
    );
    if (reason == null || reason.trim().isEmpty) return;

    setState(() {
      _busy = true;
      _actionError = null;
    });
    try {
      await ref.read(approvalsControllerProvider.notifier).reject(widget.pr.id, reason);
    } catch (e) {
      setState(() => _actionError = e is ApiException ? e.message : 'Reject failed.');
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final pr = widget.pr;
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(pr.prNumber, style: const TextStyle(fontWeight: FontWeight.bold)),
                Text('\$${pr.totalAmount}'),
              ],
            ),
            const SizedBox(height: 4),
            Text('Requested by ${pr.requesterUsername}'),
            if (pr.justification != null && pr.justification!.isNotEmpty)
              Padding(
                padding: const EdgeInsets.only(top: 4),
                child: Text(pr.justification!, style: Theme.of(context).textTheme.bodySmall),
              ),
            const SizedBox(height: 8),
            ...pr.lines.map(
              (l) => Text(
                '  ${l.itemCode} x ${l.quantity} ${l.uomCode} @ ${l.unitPrice}',
                style: Theme.of(context).textTheme.bodySmall,
              ),
            ),
            if (_actionError != null)
              Padding(
                padding: const EdgeInsets.only(top: 8),
                child: Text(_actionError!, style: TextStyle(color: Colors.red.shade700)),
              ),
            const SizedBox(height: 8),
            Row(
              mainAxisAlignment: MainAxisAlignment.end,
              children: [
                TextButton(
                  onPressed: _busy ? null : _reject,
                  child: const Text('Reject'),
                ),
                const SizedBox(width: 8),
                FilledButton(
                  onPressed: _busy ? null : _approve,
                  child: _busy
                      ? const SizedBox(
                          height: 16,
                          width: 16,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        )
                      : const Text('Approve'),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

class _RejectDialog extends StatefulWidget {
  @override
  State<_RejectDialog> createState() => _RejectDialogState();
}

class _RejectDialogState extends State<_RejectDialog> {
  final _controller = TextEditingController();

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: const Text('Reject requisition'),
      content: TextField(
        controller: _controller,
        decoration: const InputDecoration(labelText: 'Reason'),
        autofocus: true,
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(context).pop(),
          child: const Text('Cancel'),
        ),
        FilledButton(
          onPressed: () => Navigator.of(context).pop(_controller.text),
          child: const Text('Reject'),
        ),
      ],
    );
  }
}
