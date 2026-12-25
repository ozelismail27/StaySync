package com.staysync.controller.web;

import com.staysync.service.OperationsService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/audit-logs")
public class AuditLogWebController {

    private final OperationsService operationsService;

    public AuditLogWebController(OperationsService operationsService) {
        this.operationsService = operationsService;
    }

    @GetMapping
    public String listAuditLogs(Model model) {
        model.addAttribute("activePage", "audit-logs");
        model.addAttribute("logs", operationsService.recentAuditLogs());
        return "audit-logs";
    }
}
