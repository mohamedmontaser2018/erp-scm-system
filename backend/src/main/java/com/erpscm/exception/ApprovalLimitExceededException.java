package com.erpscm.exception;

/** Thrown when an approver has PR_APPROVE/PO_APPROVE but the amount exceeds their personal approval_limit. */
public class ApprovalLimitExceededException extends RuntimeException {
    public ApprovalLimitExceededException(String message) {
        super(message);
    }
}
