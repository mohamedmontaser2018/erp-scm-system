class OnhandSummary {
  final String itemCode;
  final String warehouseCode;
  final String subCode;
  final String locatorCode;
  final String quantity;

  OnhandSummary({
    required this.itemCode,
    required this.warehouseCode,
    required this.subCode,
    required this.locatorCode,
    required this.quantity,
  });

  factory OnhandSummary.fromJson(Map<String, dynamic> json) => OnhandSummary(
        itemCode: json['itemCode'] as String,
        warehouseCode: json['warehouseCode'] as String,
        subCode: json['subCode'] as String,
        locatorCode: json['locatorCode'] as String,
        quantity: json['quantity'].toString(),
      );
}
