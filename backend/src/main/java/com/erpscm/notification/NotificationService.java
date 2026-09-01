package com.erpscm.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Notification hook for state-changing events (PR submitted/approved/rejected,
 * PO created, receipt posted). A real deployment would plug in email/SMS/push
 * here; for this project the channel is intentionally a structured log line so
 * the hook point in each service is real and exercised, without pulling in an
 * external mail/SMS dependency that the portfolio can't actually test against.
 */
@Slf4j
@Service
public class NotificationService {

    public void notifyUser(Long userId, String subject, String message) {
        log.info("[notification] to_user={} subject=\"{}\" message=\"{}\"", userId, subject, message);
    }
}
