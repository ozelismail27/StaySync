package com.staysync.e2e;

import com.staysync.e2e.support.BaseE2ETest;
import com.staysync.repository.PricingRuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PricingRulesPageTest extends BaseE2ETest {

    @Autowired
    private PricingRuleRepository pricingRuleRepository;

    @BeforeEach
    void cleanDb() {
        pricingRuleRepository.deleteAll();
    }

    @Test
    void shouldCreateSeasonalAndWeekendPricingRulesAndDisplayInTable() {
        visit("/pricing-rules");

        type(By.cssSelector("[data-testid='input-rule-name']"), "Yaz Sezonu Çarpanı");
        selectByValue(By.cssSelector("[data-testid='select-rule-type']"), "SEASONAL");
        selectByValue(By.cssSelector("[data-testid='select-rule-room-type']"), "DELUXE");
        selectByValue(By.cssSelector("[data-testid='select-rule-adjustment-type']"), "MULTIPLIER");
        type(By.cssSelector("[data-testid='input-rule-adjustment-value']"), "1.25");
        setDateInput(By.cssSelector("[data-testid='input-rule-start-date']"), "2027-06-01");
        setDateInput(By.cssSelector("[data-testid='input-rule-end-date']"), "2027-08-31");
        click(By.cssSelector("[data-testid='btn-save-rule']"));

        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='pricing-rules-table']"), "Yaz Sezonu Çarpanı"
        ));

        type(By.cssSelector("[data-testid='input-rule-name']"), "Hafta Sonu Artışı");
        selectByValue(By.cssSelector("[data-testid='select-rule-type']"), "WEEKEND");
        selectByValue(By.cssSelector("[data-testid='select-rule-adjustment-type']"), "PERCENTAGE");
        type(By.cssSelector("[data-testid='input-rule-adjustment-value']"), "20");
        click(By.cssSelector("[data-testid='btn-save-rule']"));

        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='pricing-rules-table']"), "Hafta Sonu Artışı"
        ));

        String tableText = waitForVisible(By.cssSelector("[data-testid='pricing-rules-table']")).getText();
        assertTrue(tableText.contains("Yaz Sezonu Çarpanı"));
        assertTrue(tableText.contains("Hafta Sonu Artışı"));
    }
}
