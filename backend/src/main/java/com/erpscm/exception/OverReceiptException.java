package com.erpscm.exception;

/** Thrown when posting a receipt would push received_quantity past ordered_quantity on a PO line. */
public class OverReceiptException extends RuntimeException {
    public OverReceiptException(String message) {
        super(message);
    }
}
