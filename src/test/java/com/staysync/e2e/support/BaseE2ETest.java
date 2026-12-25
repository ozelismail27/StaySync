package com.staysync.e2e.support;

import com.staysync.repository.AuditLogRepository;
import com.staysync.repository.GuestRepository;
import com.staysync.repository.HousekeepingTaskRepository;
import com.staysync.repository.InvoiceRepository;
import com.staysync.repository.MaintenanceTicketRepository;
import com.staysync.repository.PaymentRepository;
import com.staysync.repository.PricingRuleRepository;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomAmenityRepository;
import com.staysync.repository.RoomRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Tag("e2e")
@ExtendWith(ScreenshotOnFailureExtension.class)
public abstract class BaseE2ETest {

    @LocalServerPort
    protected int port;

    @Autowired
    private PaymentRepository basePaymentRepository;

    @Autowired
    private InvoiceRepository baseInvoiceRepository;

    @Autowired
    private MaintenanceTicketRepository baseMaintenanceTicketRepository;

    @Autowired
    private HousekeepingTaskRepository baseHousekeepingTaskRepository;

    @Autowired
    private RoomAmenityRepository baseRoomAmenityRepository;

    @Autowired
    private ReservationRepository baseReservationRepository;

    @Autowired
    private RoomRepository baseRoomRepository;

    @Autowired
    private GuestRepository baseGuestRepository;

    @Autowired
    private PricingRuleRepository basePricingRuleRepository;

    @Autowired
    private AuditLogRepository baseAuditLogRepository;

    protected WebDriver driver;
    protected WebDriverWait wait;

    @BeforeEach
    void setUpWebDriver() {
        cleanDatabase();
        ChromeOptions options = new ChromeOptions();
        options.addArguments(
                "--headless=new",
                "--no-sandbox",
                "--disable-dev-shm-usage",
                "--disable-gpu",
                "--window-size=1920,1080"
        );
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        loginAs("admin", "admin123");
    }

    protected void cleanDatabase() {
        basePaymentRepository.deleteAll();
        baseInvoiceRepository.deleteAll();
        baseMaintenanceTicketRepository.deleteAll();
        baseHousekeepingTaskRepository.deleteAll();
        baseRoomAmenityRepository.deleteAll();
        baseReservationRepository.deleteAll();
        baseRoomRepository.deleteAll();
        baseGuestRepository.deleteAll();
        basePricingRuleRepository.deleteAll();
        baseAuditLogRepository.deleteAll();
    }

    protected void loginAs(String username, String password) {
        visit("/login");
        type(By.cssSelector("[data-testid='input-username']"), username);
        type(By.cssSelector("[data-testid='input-password']"), password);
        click(By.cssSelector("[data-testid='btn-login']"));
        wait.until(ExpectedConditions.urlContains("/dashboard"));
    }

    @AfterEach
    void tearDownWebDriver() {
        if (driver != null) {
            driver.quit();
        }
    }

    public WebDriver getDriver() {
        return driver;
    }

    protected String baseUrl() {
        return "http://localhost:" + port;
    }

    protected void visit(String path) {
        driver.get(baseUrl() + path);
    }

    protected WebElement waitForVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement waitForClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected void click(By locator) {
        waitForClickable(locator).click();
    }

    protected void type(By locator, String text) {
        WebElement element = waitForVisible(locator);
        element.clear();
        element.sendKeys(text);
    }

    protected void selectByValue(By locator, String value) {
        WebElement element = waitForVisible(locator);
        new Select(element).selectByValue(value);
    }

    protected void setDateInput(By locator, String isoDate) {
        WebElement element = waitForVisible(locator);
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('change', { bubbles: true }));",
                element,
                isoDate
        );
    }
}
