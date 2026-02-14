package hooks;

import base.BaseClass;
import base.DriverFactory;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.qameta.allure.Allure;
import org.openqa.selenium.WebDriver;
import utils.ScreenshotUtils;

import java.io.ByteArrayInputStream;

public class Scenariohook {

    private BaseClass base;

    @Before
    public void setUp() {
        base = new BaseClass();
        base.init(); // loads props, inits driver, opens baseUrl, sets explicit wait
    }

    @After
    public void tearDown(Scenario scenario) {
        WebDriver driver = DriverFactory.getDriver();
        if (scenario.isFailed() && driver != null) {
            byte[] png = ScreenshotUtils.takeScreenshotAsBytes(driver);
            Allure.addAttachment("Failure Screenshot", new ByteArrayInputStream(png));
        }
        DriverFactory.quitDriver();
    }
}