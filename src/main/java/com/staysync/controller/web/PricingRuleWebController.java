package com.staysync.controller.web;

import com.staysync.domain.enums.AdjustmentType;
import com.staysync.domain.enums.PricingRuleType;
import com.staysync.domain.enums.RoomType;
import com.staysync.dto.PricingRuleDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.service.PricingRuleService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
@RequestMapping("/pricing-rules")
public class PricingRuleWebController {

    private final PricingRuleService pricingRuleService;

    public PricingRuleWebController(PricingRuleService pricingRuleService) {
        this.pricingRuleService = pricingRuleService;
    }

    @GetMapping
    public String listRules(@RequestParam(required = false) Long editId, Model model) {
        model.addAttribute("activePage", "pricing");
        model.addAttribute("rules", pricingRuleService.findAll());
        model.addAttribute("editingRule", editId != null ? pricingRuleService.findById(editId) : null);
        model.addAttribute("ruleTypes", PricingRuleType.values());
        model.addAttribute("adjustmentTypes", AdjustmentType.values());
        model.addAttribute("roomTypes", RoomType.values());
        return "pricing-rules";
    }

    @PostMapping
    public String createRule(
            @RequestParam String name,
            @RequestParam PricingRuleType ruleType,
            @RequestParam AdjustmentType adjustmentType,
            @RequestParam BigDecimal adjustmentValue,
            @RequestParam(required = false) RoomType roomType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer minNights,
            @RequestParam(required = false) Integer minDaysBeforeCheckIn,
            @RequestParam(required = false) Integer maxDaysBeforeCheckIn,
            @RequestParam(defaultValue = "100") Integer priority,
            @RequestParam(required = false) String description,
            RedirectAttributes redirectAttributes
    ) {
        try {
            pricingRuleService.createRule(new PricingRuleDtos.PricingRuleRequest(
                    name, ruleType, adjustmentType, adjustmentValue, roomType,
                    startDate, endDate, minNights, minDaysBeforeCheckIn, maxDaysBeforeCheckIn,
                    priority, true, description
            ));
            redirectAttributes.addFlashAttribute("successMessage", "Fiyat kuralı '" + name + "' oluşturuldu.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/pricing-rules";
    }

    @PostMapping("/{id}/update")
    public String updateRule(
            @PathVariable Long id,
            @RequestParam String name,
            @RequestParam PricingRuleType ruleType,
            @RequestParam AdjustmentType adjustmentType,
            @RequestParam BigDecimal adjustmentValue,
            @RequestParam(required = false) RoomType roomType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer minNights,
            @RequestParam(required = false) Integer minDaysBeforeCheckIn,
            @RequestParam(required = false) Integer maxDaysBeforeCheckIn,
            @RequestParam(defaultValue = "100") Integer priority,
            @RequestParam(required = false) String description,
            RedirectAttributes redirectAttributes
    ) {
        try {
            pricingRuleService.updateRule(id, new PricingRuleDtos.PricingRuleRequest(
                    name, ruleType, adjustmentType, adjustmentValue, roomType,
                    startDate, endDate, minNights, minDaysBeforeCheckIn, maxDaysBeforeCheckIn,
                    priority, null, description
            ));
            redirectAttributes.addFlashAttribute("successMessage", "Fiyat kuralı '" + name + "' güncellendi.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/pricing-rules";
    }

    @PostMapping("/{id}/toggle")
    public String toggleRule(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        var rule = pricingRuleService.toggleActive(id);
        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Kural '" + rule.getName() + "' durumu: " + (rule.isActive() ? "AKTİF" : "PASİF") + "."
        );
        return "redirect:/pricing-rules";
    }

    @PostMapping("/{id}/delete")
    public String deleteRule(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        pricingRuleService.deleteRule(id);
        redirectAttributes.addFlashAttribute("successMessage", "Fiyat kuralı silindi.");
        return "redirect:/pricing-rules";
    }
}
