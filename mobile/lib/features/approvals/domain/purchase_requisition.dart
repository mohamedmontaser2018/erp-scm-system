class PrLine {
  final int id;
  final int lineNumber;
  final String itemCode;
  final String quantity;
  final String uomCode;
  final String unitPrice;
  final String lineAmount;

  PrLine({
    required this.id,
    required this.lineNumber,
    required this.itemCode,
    required this.quantity,
    required this.uomCode,
    required this.unitPrice,
    required this.lineAmount,
  });

  factory PrLine.fromJson(Map<String, dynamic> json) => PrLine(
        id: json['id'] as int,
        lineNumber: json['lineNumber'] as int,
        itemCode: json['itemCode'] as String,
        quantity: json['quantity'].toString(),
        uomCode: json['uomCode'] as String,
        unitPrice: json['unitPrice'].toString(),
        lineAmount: json['lineAmount'].toString(),
      );
}

class PurchaseRequisition {
  final int id;
  final String prNumber;
  final String requesterUsername;
  final String? justification;
  final String totalAmount;
  final String status;
  final String? rejectionReason;
  final List<PrLine> lines;

  PurchaseRequisition({
    required this.id,
    required this.prNumber,
    required this.requesterUsername,
    required this.justification,
    required this.totalAmount,
    required this.status,
    required this.rejectionReason,
    required this.lines,
  });

  factory PurchaseRequisition.fromJson(Map<String, dynamic> json) => PurchaseRequisition(
        id: json['id'] as int,
        prNumber: json['prNumber'] as String,
        requesterUsername: json['requesterUsername'] as String,
        justification: json['justification'] as String?,
        totalAmount: json['totalAmount'].toString(),
        status: json['status'] as String,
        rejectionReason: json['rejectionReason'] as String?,
        lines: (json['lines'] as List)
            .map((l) => PrLine.fromJson(l as Map<String, dynamic>))
            .toList(),
      );
}
