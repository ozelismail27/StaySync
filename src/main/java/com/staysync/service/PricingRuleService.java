package com.staysync.service;

import com.staysync.domain.entity.PricingRule;
import com.staysync.dto.PricingRuleDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.exception.ResourceNotFoundException;
import com.staysync.repository.PricingRuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PricingRuleService {

    private final PricingRuleRepository pricingRuleRepository;

    public PricingRuleService(PricingRuleRepository pricingRuleRepository) {
        this.pricingRuleRepository = pricingRuleRepository;
    }

    @Transactional(readOnly = true)
    public List<PricingRule> findAll() {
        return pricingRuleRepository.findAllByOrderByPriorityAscNameAsc();
    }

    @Transactional(readOnly = true)
    public PricingRule findById(Long id) {
        return pricingRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pricing rule not found with id: " + id));
    }

    @Transactional
    public PricingRule createRule(PricingRuleDtos.PricingRuleRequest request) {
        if (request.startDate() != null && request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw new BusinessRuleException("Pricing rule end date cannot be before start date.");
        }

        PricingRule rule = new PricingRule();
        rule.setName(request.name().trim());
        rule.setRuleType(request.ruleType());
        rule.setAdjustmentType(request.adjustmentType());
        rule.setAdjustmentValue(request.adjustmentValue());
        rule.setRoomType(request.roomType());
        rule.setStartDate(request.startDate());
        rule.setEndDate(request.endDate());
        rule.setMinNights(request.minNights());
        rule.setMinDaysBeforeCheckIn(request.minDaysBeforeCheckIn());
        rule.setMaxDaysBeforeCheckIn(request.maxDaysBeforeCheckIn());
        rule.setPriority(request.priority() != null ? request.priority() : 100);
        rule.setActive(request.active() == null || request.active());
        rule.setDescription(request.description());

        return pricingRuleRepository.save(rule);
    }

    @Transactional
    public PricingRule updateRule(Long id, PricingRuleDtos.PricingRuleRequest request) {
        if (request.startDate() != null && request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw new BusinessRuleException("Pricing rule end date cannot be before start date.");
        }

        PricingRule rule = findById(id);
        rule.setName(request.name().trim());
        rule.setRuleType(request.ruleType());
        rule.setAdjustmentType(request.adjustmentType());
        rule.setAdjustmentValue(request.adjustmentValue());
        rule.setRoomType(request.roomType());
        rule.setStartDate(request.startDate());
        rule.setEndDate(request.endDate());
        rule.setMinNights(request.minNights());
        rule.setMinDaysBeforeCheckIn(request.minDaysBeforeCheckIn());
        rule.setMaxDaysBeforeCheckIn(request.maxDaysBeforeCheckIn());
        rule.setPriority(request.priority() != null ? request.priority() : 100);
        if (request.active() != null) {
            rule.setActive(request.active());
        }
        rule.setDescription(request.description());
        return pricingRuleRepository.save(rule);
    }

    @Transactional
    public PricingRule toggleActive(Long id) {
        PricingRule rule = findById(id);
        rule.setActive(!rule.isActive());
        return pricingRuleRepository.save(rule);
    }

    @Transactional
    public void deleteRule(Long id) {
        PricingRule rule = findById(id);
        pricingRuleRepository.delete(rule);
    }
}
