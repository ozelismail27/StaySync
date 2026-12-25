package com.staysync.e2e.support;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ScreenshotOnFailureExtension implements AfterTestExecutionCallback {

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @Override
    public void afterTestExecution(ExtensionContext context) throws Exception {
        if (context.getExecutionException().isEmpty()) {
            return;
        }

        Object testInstance = context.getRequiredTestInstance();
        if (!(testInstance instanceof BaseE2ETest baseTest)) {
            return;
        }

        WebDriver driver = baseTest.getDriver();
        if (!(driver instanceof TakesScreenshot screenshotDriver)) {
            return;
        }

        Path screenshotsDir = Paths.get("target", "screenshots");
        Files.createDirectories(screenshotsDir);

        String className = context.getRequiredTestClass().getSimpleName();
        String methodName = context.getRequiredTestMethod().getName();
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        Path targetFile = screenshotsDir.resolve(className + "_" + methodName + "_" + timestamp + ".png");

        byte[] pngBytes = screenshotDriver.getScreenshotAs(OutputType.BYTES);
        Files.write(targetFile, pngBytes);
    }
}
