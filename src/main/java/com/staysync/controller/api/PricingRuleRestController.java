package com.staysync.controller.api;

import com.staysync.dto.PricingRuleDtos;
import com.staysync.service.PricingRuleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pricing-rules")
public class PricingRuleRestController {

    private final PricingRuleService pricingRuleService;

    public PricingRuleRestController(PricingRuleService pricingRuleService) {
        this.pricingRuleService = pricingRuleService;
    }

    @GetMapping
    public List<PricingRuleDtos.PricingRuleResponse> listRules() {
        return pricingRuleService.findAll().stream()
                .map(PricingRuleDtos.PricingRuleResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PricingRuleDtos.PricingRuleResponse createRule(
            @Valid @RequestBody PricingRuleDtos.PricingRuleRequest request
    ) {
        return PricingRuleDtos.PricingRuleResponse.from(pricingRuleService.createRule(request));
    }

    @PatchMapping("/{id}/toggle")
    public PricingRuleDtos.PricingRuleResponse toggleRule(@PathVariable Long id) {
        return PricingRuleDtos.PricingRuleResponse.from(pricingRuleService.toggleActive(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRule(@PathVariable Long id) {
        pricingRuleService.deleteRule(id);
    }
}
