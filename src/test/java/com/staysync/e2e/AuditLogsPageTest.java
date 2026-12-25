package com.staysync.e2e;

import com.staysync.e2e.support.BaseE2ETest;
import com.staysync.repository.AuditLogRepository;
import com.staysync.service.OperationsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AuditLogsPageTest extends BaseE2ETest {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private OperationsService operationsService;

    @BeforeEach
    void cleanAndSeed() {
        auditLogRepository.deleteAll();
        operationsService.recordAudit("admin", "CREATE_ROOM", "Room", "704", "Oda 704 oluşturuldu");
    }

    @Test
    void shouldDisplayAuditLogsAsAdmin() {
        visit("/audit-logs");

        String tableText = waitForVisible(By.cssSelector("[data-testid='audit-logs-table']")).getText();
        assertTrue(tableText.contains("CREATE_ROOM"));
        assertTrue(tableText.contains("Oda 704 oluşturuldu"));
    }
}
