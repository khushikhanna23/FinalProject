package base;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.ConfigReader;
import java.util.*;
import java.time.Duration;
import java.util.Properties;

/**
 * BaseClass: loads properties, initializes driver via DriverFactory,
 * opens base URL, sets up WebDriverWait (explicit).
 */
public class BaseClass {

    protected WebDriver driver;
    protected WebDriverWait wait;
    protected Properties props;

    private static final Logger log = LogManager.getLogger(BaseClass.class);

    public void init() {
        // 1) Load properties
        props = ConfigReader.getProperties(); // singleton-like

        // 2) Initialize driver
        String browser = props.getProperty("browser", "chrome");
        DriverFactory.initDriver(browser);
        driver = DriverFactory.getDriver();

        // 3) Explicit wait
        long waitSec = Long.parseLong(props.getProperty("explicitWait", "25"));
        wait = new WebDriverWait(driver, Duration.ofSeconds(waitSec));

        // 4) Open base URL
        String baseUrl = props.getProperty("baseUrl", "https://www.makemytrip.com/");
        log.info("Navigating to base URL: {}", baseUrl);
        driver.get(baseUrl);
    }

    public WebDriver getDriver() {
        return driver;
    }

    public WebDriverWait getWait() {
        return wait;
    }

    public Properties getProps() {
        return props;
    }
}