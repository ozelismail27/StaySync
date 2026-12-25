package com.staysync.e2e;

import com.staysync.e2e.support.BaseE2ETest;
import com.staysync.repository.AmenityRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AmenitiesPageTest extends BaseE2ETest {

    @Autowired
    private AmenityRepository amenityRepository;

    @AfterEach
    void cleanCreatedAmenity() {
        amenityRepository.findByNameIgnoreCase("Özel Balkon").ifPresent(amenityRepository::delete);
    }

    @Test
    void shouldCreateAmenityAndDisplayInTable() {
        visit("/amenities");

        type(By.cssSelector("[data-testid='input-amenity-name']"), "Özel Balkon");
        type(By.cssSelector("[data-testid='input-amenity-description']"), "Deniz manzaralı balkon");
        click(By.cssSelector("[data-testid='btn-create-amenity']"));

        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("[data-testid='amenities-table']"), "Özel Balkon"
        ));
        assertTrue(waitForVisible(By.cssSelector("[data-testid='amenities-table']")).getText().contains("Özel Balkon"));
    }
}
