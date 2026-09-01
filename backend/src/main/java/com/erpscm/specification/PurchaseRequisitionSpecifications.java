package com.erpscm.specification;

import com.erpscm.entity.PrStatus;
import com.erpscm.entity.PurchaseRequisition;
import org.springframework.data.jpa.domain.Specification;

/** Dynamic filters for the PR list/"my approvals" screen. */
public final class PurchaseRequisitionSpecifications {

    private PurchaseRequisitionSpecifications() {
    }

    public static Specification<PurchaseRequisition> hasStatus(PrStatus status) {
        return (root, query, cb) -> status == null ? cb.conjunction() : cb.equal(root.get("status"), status);
    }

    public static Specification<PurchaseRequisition> requestedBy(Long userId) {
        return (root, query, cb) -> userId == null ? cb.conjunction() : cb.equal(root.get("requester").get("id"), userId);
    }
}
