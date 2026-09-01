import 'package:flutter_test/flutter_test.dart';
import 'package:mobile/features/approvals/domain/purchase_requisition.dart';
import 'package:mobile/features/receiving/domain/purchase_order.dart';

void main() {
  group('PurchaseRequisition.fromJson', () {
    test('parses a full backend response', () {
      final json = {
        'id': 7,
        'prNumber': 'PR-000007',
        'requesterId': 2,
        'requesterUsername': 'rrequester',
        'justification': 'office supplies',
        'totalAmount': '150.00',
        'status': 'PENDING_APPROVAL',
        'approvedById': null,
        'approvedAt': null,
        'rejectionReason': null,
        'version': 0,
        'lines': [
          {
            'id': 11,
            'lineNumber': 1,
            'itemId': 3,
            'itemCode': 'ITEM-A4PAPER',
            'quantity': '10.0000',
            'uomCode': 'BOX',
            'unitPrice': '15.00',
            'lineAmount': '150.00',
          }
        ],
      };

      final pr = PurchaseRequisition.fromJson(json);

      expect(pr.id, 7);
      expect(pr.prNumber, 'PR-000007');
      expect(pr.status, 'PENDING_APPROVAL');
      expect(pr.lines, hasLength(1));
      expect(pr.lines.first.itemCode, 'ITEM-A4PAPER');
      expect(pr.lines.first.lineAmount, '150.00');
    });
  });

  group('PoLine.remaining', () {
    test('computes ordered minus received', () {
      final line = PoLine(
        id: 1,
        lineNumber: 1,
        itemCode: 'ITEM-LAPTOP',
        orderedQuantity: '10.0000',
        receivedQuantity: '4.0000',
        uomCode: 'EA',
      );

      expect(line.remaining, 6.0);
    });

    test('is zero when fully received', () {
      final line = PoLine(
        id: 1,
        lineNumber: 1,
        itemCode: 'ITEM-LAPTOP',
        orderedQuantity: '10.0000',
        receivedQuantity: '10.0000',
        uomCode: 'EA',
      );

      expect(line.remaining, 0.0);
    });
  });

  group('PurchaseOrder.fromJson', () {
    test('parses lines and preserves status', () {
      final json = {
        'id': 5,
        'poNumber': 'PO-000005',
        'sourcePrId': 7,
        'supplierId': 1,
        'supplierName': 'Northwind Office Supply Co.',
        'warehouseId': 1,
        'warehouseCode': 'WH-MAIN',
        'totalAmount': '150.00',
        'status': 'OPEN',
        'version': 0,
        'lines': [
          {
            'id': 21,
            'lineNumber': 1,
            'itemId': 3,
            'itemCode': 'ITEM-A4PAPER',
            'orderedQuantity': '10.0000',
            'receivedQuantity': '0.0000',
            'uomCode': 'BOX',
            'unitPrice': '15.00',
            'lineAmount': '150.00',
            'status': 'OPEN',
          }
        ],
      };

      final po = PurchaseOrder.fromJson(json);

      expect(po.poNumber, 'PO-000005');
      expect(po.status, 'OPEN');
      expect(po.lines.single.remaining, 10.0);
    });
  });
}
