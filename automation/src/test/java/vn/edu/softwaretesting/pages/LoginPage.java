package vn.edu.softwaretesting.pages;

import java.time.Duration;

import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class LoginPage {

    private static final By USERNAME = By.id("user-name");
    private static final By PASSWORD = By.id("password");
    private static final By LOGIN_BUTTON = By.id("login-button");
    private static final By INVENTORY = By.id("inventory_container");
    private static final By ERROR = By.cssSelector("[data-test='error']");

    /**
     * Thời gian dừng sau khi đăng nhập (ms) để người xem kịp quan sát
     * kết quả (thông báo lỗi hoặc trang inventory). Ghi đè bằng
     * -DloginPauseMillis=0 nếu không cần (ví dụ khi chạy trên CI).
     */
    private static final long LOGIN_PAUSE_MILLIS =
            Long.getLong("loginPauseMillis", 2000L);

    private final WebDriver driver;
    private final WebDriverWait wait;
    private final String baseUrl;

    public LoginPage(WebDriver driver, String baseUrl) {
        this.driver = driver;
        this.baseUrl = baseUrl;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(8));
    }

    public LoginPage open() {
        driver.get(baseUrl);
        wait.until(ExpectedConditions.visibilityOfElementLocated(USERNAME));

        // Dừng lại để người xem kịp nhìn thấy trang đăng nhập
        pause(LOGIN_PAUSE_MILLIS);
        return this;
    }

    public LoginResult login(String username, String password) {
        driver.findElement(USERNAME).sendKeys(username);
        driver.findElement(PASSWORD).sendKeys(password);
        driver.findElement(LOGIN_BUTTON).click();

        try {
            wait.until(ExpectedConditions.or(
                    ExpectedConditions.visibilityOfElementLocated(INVENTORY),
                    ExpectedConditions.visibilityOfElementLocated(ERROR)));
        } catch (TimeoutException exception) {
            return new LoginResult(false, driver.getCurrentUrl(),
                    "No success or error state appeared within the timeout");
        }

        boolean accepted = !driver.findElements(INVENTORY).isEmpty();
        String message = accepted
                ? "Login accepted"
                : driver.findElement(ERROR).getText();

        // Dừng lại để người xem kịp nhìn thấy kết quả đăng nhập
        pause(LOGIN_PAUSE_MILLIS);
        return new LoginResult(accepted, driver.getCurrentUrl(), message);
    }

    private void pause(long millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public record LoginResult(boolean accepted, String currentUrl,
                              String message) {
    }
}
