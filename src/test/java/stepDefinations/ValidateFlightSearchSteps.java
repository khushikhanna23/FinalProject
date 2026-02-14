package stepDefinations;

import base.DriverFactory;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;

import pages.HomePage;
import pages.ResultPage;
import utils.ConfigReader;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Properties;

import static org.testng.Assert.assertTrue;

public class ValidateFlightSearchSteps {

    private final WebDriver driver = DriverFactory.getDriver();
    private final Properties props = ConfigReader.getProperties();
    private final WebDriverWait shortWait = new WebDriverWait(driver, Duration.ofSeconds(12));
    
    private HomePage homePage;
    private ResultPage resultPage;

    @Given("user opens MakeMyTrip website")
    public void user_opens_make_my_trip_website() {
        homePage = new HomePage(driver);
        homePage.closeLoginPopup();
    }

    @When("user searches flight using property data")
    public void user_searches_flight_using_property_data() throws InterruptedException {
    	System.out.println("REACHED WHEN**");
        String fromCity = props.getProperty("fromCity", "New Delhi");
        String toCity   = props.getProperty("toCity", "Mumbai");
        System.out.println("***GET IS WORKING");

        // Select cities (robust keyboard autosuggest)
        homePage.selectFromCity(fromCity);
        Thread.sleep(3000);
        System.out.println("***FROM DONE");
        homePage.selectToCity(toCity);
        Thread.sleep(3000);
        System.out.println("***TO DONE");
        // Either pick a specific date from properties, or pick the cheapest visible
        String dep = props.getProperty("departureDay", "").trim();
        Thread.sleep(3000);
        System.out.println("***DEPARTURE DAY DONE");
        if (!dep.isEmpty()) {
        	System.out.println("REACHED IF");
            homePage.selectDepartureDate(dep); 
            System.out.println("***DATE SELECTED");
            // e.g. "Feb 20 2026"
        } else {
            homePage.selectCheapestDepartureDateAndPrint();
        }
        
       // import org.openqa.selenium.*;
       // import org.openqa.selenium.support.ui.ExpectedConditions;
       // import org.openqa.selenium.support.ui.WebDriverWait;
       

        class HomePage {
            private final WebDriver driver;
            private final WebDriverWait wait;

            public HomePage(WebDriver driver) {
                this.driver = driver;
                this.wait = new WebDriverWait(driver, Duration.ofSeconds(20));
            }

            // --- Adjust these selectors if MMT changes DOM ---
            private final By departureLabel = By.xpath("//label[@for='departure']");
            private final By dayCell        = By.cssSelector("div.DayPicker-Day");                    // calendar cells
            private final By dayFare        = By.cssSelector("p.todayPrice, p.fare, p.price");        // price inside cell

            private WebElement clickable(By by) {
                return wait.until(ExpectedConditions.elementToBeClickable(by));
            }
            private void safeClick(WebElement el) {
                try { el.click(); }
                catch (ElementClickInterceptedException e) {
                    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
                }
            }
            private void safeClick(By by) { safeClick(clickable(by)); }

            /**
             * Open the calendar, pick the date with the cheapest visible fare, and print:
             *  - Date (aria-label, e.g., "Tue, 24 Feb 2026")
             *  - Price (₹)
             * Returns the cheapest price (₹), or -1 if none found.
             */
            public int pickCheapestDepartureDateAndPrint() {
                // Open calendar
                safeClick(departureLabel);

                // Ensure calendar is in view (helps rendering)
                try { ((JavascriptExecutor) driver).executeScript("window.scrollBy(0, 200)"); } catch (Exception ignored) {}

                List<WebElement> days = driver.findElements(dayCell);

                int min = Integer.MAX_VALUE;
                WebElement cheapestDay = null;

                for (WebElement day : days) {
                    try {
                        // skip disabled/out-of-month cells
                        String cls = (day.getAttribute("class") + "").toLowerCase();
                        if (cls.contains("disabled") || cls.contains("outside")) continue;

                        WebElement fareEl = day.findElement(dayFare);
                        String digits = fareEl.getText().replaceAll("[^0-9]", "");
                        if (!digits.isEmpty()) {
                            int price = Integer.parseInt(digits);
                            if (price < min) {
                                min = price;
                                cheapestDay = day;
                            }
                        }
                    } catch (NoSuchElementException ignored) {
                        // day without a visible fare
                    } catch (Exception ignored) {}
                }

                if (cheapestDay != null) {
                    // Read a human-friendly date label if present
                    String dateLabel = cheapestDay.getAttribute("aria-label"); // usually like "Tue, 24 Feb 2026"

                    // Click the cheapest date
                    safeClick(cheapestDay);

                    // Print to console
                    System.out.println("Cheapest Fare: ₹" + min + (dateLabel != null ? " | Date: " + dateLabel : ""));

                    // Close calendar softly (optional)
                    try { driver.findElement(By.tagName("body")).click(); } catch (Exception ignored) {}

                    return min;
                } else {
                    System.out.println("Cheapest Fare: N/A (no prices visible in current calendar view)");
                    try { driver.findElement(By.tagName("body")).click(); } catch (Exception ignored) {}
                    return -1;
                }
            }
        }

        // Click Search
       // homePage.clickSearch();

        // 🔁 Switch to results window/tab if a new one opened; otherwise same tab
       // switchToResultsWindow(driver, 8);

        // Also make sure URL suggests we are on results and DOM is ready
       // waitForResultsUrlAndDom(driver, 20, 15);
        
        
    }

    @Then("flight result should be displayed")
    public void flight_result_should_be_displayed() {
        resultPage = new ResultPage(driver);
        int cheapest = resultPage.getCheapestPrice();
        System.out.println("Cheapest Price Found: ₹" + cheapest);
        assertTrue(cheapest > 0, "Expected cheapest price > 0");
    }

    // =========================
    // Helpers (add these)
    // =========================

    /**
     * If MakeMyTrip opens results in a new window/tab, switch to it.
     * If no new window appears within timeout, keep the current one.
     */
    private void switchToResultsWindow(WebDriver driver, long timeoutSeconds) {
        String current = driver.getWindowHandle();
        long deadline = System.currentTimeMillis() + timeoutSeconds * 1000L;

        while (System.currentTimeMillis() < deadline) {
            try {
                for (String handle : driver.getWindowHandles()) {
                    if (!handle.equals(current)) {
                        driver.switchTo().window(handle);
                        return;
                    }
                }
                // small spin wait (no Thread.sleep)
                Thread.onSpinWait();
            } catch (Exception ignored) {
                // keep trying until deadline
            }
        }
        // No new window opened -> results might be in the same tab; that's fine.
    }

    /**
     * Ensure we are on a results-like URL and DOM is ready.
     * This is helpful when results open in same tab and need time to hydrate.
     */
    private void waitForResultsUrlAndDom(WebDriver driver, long urlTimeoutSec, long domTimeoutSec) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(urlTimeoutSec))
                    .until((ExpectedCondition<Boolean>) d -> {
                        String u = d.getCurrentUrl().toLowerCase(Locale.ROOT);
                        return u.contains("flight") || u.contains("flights") || u.contains("search");
                    });
        } catch (Exception ignored) {}

        try {
            new WebDriverWait(driver, Duration.ofSeconds(domTimeoutSec))
                    .until((ExpectedCondition<Boolean>) d ->
                            "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
        } catch (Exception ignored) {}
    }
}