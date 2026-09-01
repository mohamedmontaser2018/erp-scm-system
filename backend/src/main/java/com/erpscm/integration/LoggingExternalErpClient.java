package com.erpscm.integration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LoggingExternalErpClient implements ExternalErpClient {

    @Override
    public void pushReceiptPosted(Long receiptId, String receiptNumber) {
        log.info("[integration] would push receipt {} ({}) to external ERP/finance system", receiptId, receiptNumber);
    }
}
