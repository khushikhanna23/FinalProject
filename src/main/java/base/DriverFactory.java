package base;



import io.github.bonigarcia.wdm.WebDriverManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.Duration;

/**
 * Thread-safe WebDriver factory using ThreadLocal.
 * Supports Chrome; extend for other browsers if needed.
 */
public class DriverFactory {

    private static final Logger log = LogManager.getLogger(DriverFactory.class);
    private static final ThreadLocal<WebDriver> tlDriver = new ThreadLocal<>();

    private DriverFactory() {}

    public static void initDriver(String browser) {
        if (tlDriver.get() != null) return;

        if (browser == null || browser.isBlank() || browser.equalsIgnoreCase("chrome")) {
            log.info("Initializing Chrome browser instance...");
            WebDriverManager.chromedriver().setup();
            ChromeOptions options = new ChromeOptions();
            options.setPageLoadStrategy(PageLoadStrategy.NORMAL);
            options.addArguments("--disable-notifications");
            options.addArguments("--remote-allow-origins=*");
            // Uncomment for headless in CI:
            // options.addArguments("--headless=new");
            tlDriver.set(new ChromeDriver(options));
        } else {
            throw new IllegalArgumentException("Unsupported browser: " + browser);
        }

        WebDriver driver = tlDriver.get();
        driver.manage().window().maximize();
        // Use explicit waits only; keep implicit 0
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
        log.info("Browser initialized and maximized.");
    }

    public static WebDriver getDriver() {
        return tlDriver.get();
    }

    public static void quitDriver() {
        WebDriver driver = tlDriver.get();
        if (driver != null) {
            log.info("Quitting WebDriver...");
            driver.quit();
            tlDriver.remove();
        }
    }
}