package com.erpscm.integration;

/**
 * Seam for outbound integration with an external ERP/finance system (e.g.
 * pushing a posted receipt so an AP module can three-way-match it against a
 * supplier invoice). Out of scope for this build's supplier-invoice/payment
 * flow, but the interface documents where that integration would attach
 * without requiring the receipt-posting transaction to know about it.
 */
public interface ExternalErpClient {
    void pushReceiptPosted(Long receiptId, String receiptNumber);
}
