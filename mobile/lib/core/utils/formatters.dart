/// Small formatting helpers shared across features (kept dependency-free -
/// no intl package needed for this scope).
class Formatters {
  Formatters._();

  static String money(String amount) {
    final value = double.tryParse(amount);
    if (value == null) return amount;
    return value.toStringAsFixed(2);
  }
}
