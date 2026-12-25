package com.staysync.controller.web;

import com.staysync.repository.PaymentRepository;
import com.staysync.service.InvoicePaymentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/payments")
public class PaymentWebController {

    private final PaymentRepository paymentRepository;
    private final InvoicePaymentService invoicePaymentService;

    public PaymentWebController(PaymentRepository paymentRepository, InvoicePaymentService invoicePaymentService) {
        this.paymentRepository = paymentRepository;
        this.invoicePaymentService = invoicePaymentService;
    }

    @GetMapping
    public String listPayments(Model model) {
        model.addAttribute("activePage", "payments");
        model.addAttribute("payments", paymentRepository.findAllByOrderByPaidAtDesc());
        model.addAttribute("invoices", invoicePaymentService.findAllInvoices());
        return "payments";
    }

    @PostMapping
    public String recordPayment(
            @RequestParam Long invoiceId,
            @RequestParam BigDecimal amount,
            @RequestParam String paymentMethod,
            @RequestParam(required = false) String referenceCode,
            RedirectAttributes redirectAttributes
    ) {
        invoicePaymentService.recordPayment(invoiceId, amount, paymentMethod, referenceCode);
        redirectAttributes.addFlashAttribute("successMessage", "Ödeme kaydı alındı.");
        return "redirect:/payments";
    }
}
