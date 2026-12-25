package com.staysync.controller.web;

import com.staysync.service.InvoicePaymentService;
import com.staysync.service.ReservationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/invoices")
public class InvoiceWebController {

    private final InvoicePaymentService invoicePaymentService;
    private final ReservationService reservationService;

    public InvoiceWebController(InvoicePaymentService invoicePaymentService, ReservationService reservationService) {
        this.invoicePaymentService = invoicePaymentService;
        this.reservationService = reservationService;
    }

    @GetMapping
    public String listInvoices(Model model) {
        model.addAttribute("activePage", "invoices");
        model.addAttribute("invoices", invoicePaymentService.findAllInvoices());
        model.addAttribute("reservations", reservationService.findAll());
        return "invoices";
    }

    @PostMapping
    public String issueInvoice(@RequestParam Long reservationId, RedirectAttributes redirectAttributes) {
        var invoice = invoicePaymentService.issueInvoice(reservationId);
        redirectAttributes.addFlashAttribute("successMessage", "Fatura kesildi: " + invoice.getInvoiceNumber());
        return "redirect:/invoices";
    }
}
