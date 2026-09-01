package com.erpscm.audit;

import com.erpscm.entity.AuditLog;
import com.erpscm.repository.AuditLogRepository;
import com.erpscm.security.AppUserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes a real audit_logs row for every state-changing action. Called
 * synchronously, in the SAME transaction as the business change it records,
 * so an audit entry and the change it describes are committed or rolled back
 * together — no risk of a state change landing without its audit trail.
 *
 * Uses its own private classic (com.fasterxml.jackson) ObjectMapper rather
 * than injecting a Spring-managed one: this Boot version's autoconfigured
 * JSON bean is the newer tools.jackson JsonMapper, so no
 * com.fasterxml.jackson.databind.ObjectMapper bean is registered — but the
 * classic jackson-databind jar is still on the classpath transitively (via
 * jjwt-jackson), so a locally-owned instance works fine for this simple
 * "serialize old/new state to a string" use case.
 */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String entity, Long entityId, String action, Object oldValue, Object newValue) {
        AuditLog log = new AuditLog();
        log.setUserId(currentUserId());
        log.setEntity(entity);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setOldValue(toJson(oldValue));
        log.setNewValue(toJson(newValue));
        auditLogRepository.save(log);
    }

    private Long currentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserPrincipal principal) {
            return principal.getUserId();
        }
        return null;
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }
}
