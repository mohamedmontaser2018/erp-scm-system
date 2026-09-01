class PoLine {
  final int id;
  final int lineNumber;
  final String itemCode;
  final String orderedQuantity;
  final String receivedQuantity;
  final String uomCode;

  PoLine({
    required this.id,
    required this.lineNumber,
    required this.itemCode,
    required this.orderedQuantity,
    required this.receivedQuantity,
    required this.uomCode,
  });

  double get remaining => double.parse(orderedQuantity) - double.parse(receivedQuantity);

  factory PoLine.fromJson(Map<String, dynamic> json) => PoLine(
        id: json['id'] as int,
        lineNumber: json['lineNumber'] as int,
        itemCode: json['itemCode'] as String,
        orderedQuantity: json['orderedQuantity'].toString(),
        receivedQuantity: json['receivedQuantity'].toString(),
        uomCode: json['uomCode'] as String,
      );
}

class PurchaseOrder {
  final int id;
  final String poNumber;
  final String supplierName;
  final String warehouseCode;
  final String status;
  final List<PoLine> lines;

  PurchaseOrder({
    required this.id,
    required this.poNumber,
    required this.supplierName,
    required this.warehouseCode,
    required this.status,
    required this.lines,
  });

  factory PurchaseOrder.fromJson(Map<String, dynamic> json) => PurchaseOrder(
        id: json['id'] as int,
        poNumber: json['poNumber'] as String,
        supplierName: json['supplierName'] as String,
        warehouseCode: json['warehouseCode'] as String,
        status: json['status'] as String,
        lines: (json['lines'] as List)
            .map((l) => PoLine.fromJson(l as Map<String, dynamic>))
            .toList(),
      );
}

class Subinventory {
  final int id;
  final String subCode;
  final String name;

  Subinventory({required this.id, required this.subCode, required this.name});

  factory Subinventory.fromJson(Map<String, dynamic> json) => Subinventory(
        id: json['id'] as int,
        subCode: json['subCode'] as String,
        name: json['name'] as String,
      );
}

class StockLocator {
  final int id;
  final int subinventoryId;
  final String locatorCode;

  StockLocator({required this.id, required this.subinventoryId, required this.locatorCode});

  factory StockLocator.fromJson(Map<String, dynamic> json) => StockLocator(
        id: json['id'] as int,
        subinventoryId: json['subinventoryId'] as int,
        locatorCode: json['locatorCode'] as String,
      );
}
