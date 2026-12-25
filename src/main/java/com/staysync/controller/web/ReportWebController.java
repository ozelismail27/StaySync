package com.staysync.controller.web;

import com.staysync.exception.BusinessRuleException;
import com.staysync.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
@RequestMapping("/reports")
public class ReportWebController {

    private final ReportService reportService;

    public ReportWebController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public String reports(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Model model
    ) {
        LocalDate effectiveStart = startDate != null ? startDate : LocalDate.now().minusDays(6);
        LocalDate effectiveEnd = endDate != null ? endDate : LocalDate.now().plusDays(7);

        model.addAttribute("activePage", "reports");
        model.addAttribute("startDate", effectiveStart);
        model.addAttribute("endDate", effectiveEnd);

        try {
            model.addAttribute("report", reportService.generateReport(effectiveStart, effectiveEnd));
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
        }
        return "reports";
    }
}
