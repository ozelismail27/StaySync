package com.staysync.repository;

import com.staysync.domain.entity.PricingRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PricingRuleRepository extends JpaRepository<PricingRule, Long> {

    List<PricingRule> findByActiveTrueOrderByPriorityAscIdAsc();

    List<PricingRule> findAllByOrderByPriorityAscNameAsc();
}
