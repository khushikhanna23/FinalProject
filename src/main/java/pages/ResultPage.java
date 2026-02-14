package pages;

import io.qameta.allure.Step;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Results page:
 * - Robust wait for flight results using multiple container locators OR price presence via JS
 * - Collect all visible prices (via several selector families; JS fallback)
 * - Compute & return the cheapest price
 */
public class ResultPage {

    private final WebDriver driver;
    private final WebDriverWait wait;
    private static final Logger log = LogManager.getLogger(ResultPage.class);

    public ResultPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    // ---------- Progress / containers ----------
    private final By progressSkeleton = By.cssSelector(
            "div.loadingWrapper, div.skeletonWrapper, div.loader, div.progressBar, div.shimmerWrapper");

    // Try multiple container families (MakeMyTrip changes CSS across builds)
    private final By[] resultsContainers = new By[] {
            By.cssSelector("section[data-cy='FlightSearchResult']"),
            By.cssSelector("div.flightResults, div.fli-list, div.resultsOuter"),
            By.cssSelector("div.resultsInner, div.listingCardWrap, div.appendBottom15"),
            By.cssSelector("div.chunk-container, div.makeFlex.column, div.rightBlock")
    };

    // ---------- Price selectors (families) ----------
    private final By[] priceSelectors = new By[] {
            // Typical sections & number spans
            By.cssSelector("div.priceSection .num"),
            By.cssSelector("div.priceSection span"),
            // Common price text classes used in some builds
            By.cssSelector("span.money_value, span.num"),
            By.cssSelector("p.blackText, p.blackText.fontSize18"),
            // Generic price container fallbacks
            By.cssSelector("div.flight-price, div.price, span[class*='price'], div[class*='price']")
    };

    private boolean isDisplayed(WebElement el) {
        try {
            return el != null && el.isDisplayed() && el.getSize().height > 0 && el.getSize().width > 0;
        } catch (StaleElementReferenceException e) {
            return false;
        }
    }

    private boolean anyContainerPresent() {
        for (By by : resultsContainers) {
            List<WebElement> list = driver.findElements(by);
            if (!list.isEmpty()) {
                for (WebElement el : list) {
                    if (isDisplayed(el)) return true;
                }
            }
        }
        return false;
    }

    private long visibleRupeePriceCountJS() {
        try {
            Object result = ((JavascriptExecutor) driver).executeScript(
                    "return Array.from(document.querySelectorAll('*'))"
                  + ".filter(e => e && e.offsetParent !== null && e.innerText && /₹\\s*\\d{3,}/.test(e.innerText)).length;");
            if (result instanceof Long) return (Long) result;
            if (result instanceof Number) return ((Number) result).longValue();
            return 0L;
        } catch (Exception e) {
            return 0L;
        }
    }

    @Step("Wait for flight results to render")
    public void waitForResults() {
        // 1) Let skeletons disappear (if present)
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.invisibilityOfElementLocated(progressSkeleton));
        } catch (Exception ignored) {}

        // 2) Wait until either a known container appears OR we see any visible ₹ price via JS.
        wait.until(driver1 -> {
            boolean containers = anyContainerPresent();
            long priceCount = visibleRupeePriceCountJS();
            log.debug("Results wait: containersPresent={}, priceCount={}", containers, priceCount);
            return containers || priceCount > 0;
        });

        log.info("Results seem to be present (container or visible ₹ price detected).");
    }

    private List<WebElement> collectPriceElementsBySelectors() {
        List<WebElement> elems = new ArrayList<>();
        for (By by : priceSelectors) {
            try {
                List<WebElement> found = driver.findElements(by);
                for (WebElement el : found) {
                    if (isDisplayed(el)) elems.add(el);
                }
            } catch (Exception ignored) {}
        }
        return elems;
    }

    private List<String> collectPriceTextsViaJS() {
        try {
            Object result = ((JavascriptExecutor) driver).executeScript(
                    "return Array.from(document.querySelectorAll('*'))"
                  + ".filter(e => e && e.offsetParent !== null && e.innerText && /₹\\s*\\d{3,}/.test(e.innerText))"
                  + ".map(e => e.innerText);");
            if (result instanceof List) {
                //noinspection unchecked
                return (List<String>) result;
            }
        } catch (Exception ignored) {}
        return Collections.emptyList();
    }

    @Step("Collect all visible prices from results page")
    public List<Integer> collectAllPrices() {
        List<Integer> prices = new ArrayList<>();

        // First: CSS selector families
        List<WebElement> candidates = collectPriceElementsBySelectors();
        for (WebElement el : candidates) {
            try {
                String text = el.getText();
                if (text == null || text.isBlank()) continue;
                String digits = text.replaceAll("[^0-9]", "");
                if (digits.length() >= 3) {
                    prices.add(Integer.parseInt(digits));
                }
            } catch (Exception ignored) {}
        }

        // Fallback: JS scan of visible text nodes with ₹ and digits
        if (prices.isEmpty()) {
            List<String> texts = collectPriceTextsViaJS();
            for (String t : texts) {
                String digits = t.replaceAll("[^0-9]", "");
                if (digits.length() >= 3) {
                    try { prices.add(Integer.parseInt(digits)); } catch (Exception ignored) {}
                }
            }
        }

        log.info("Collected {} price entries.", prices.size());
        return prices;
    }

    @Step("Find cheapest price from collected prices")
    public int getCheapestPrice() {
        waitForResults();

        // small progressive scroll to reveal more cards if needed
        try {
            int attempts = 3;
            int previousCount = collectAllPrices().size();
            for (int i = 0; i < attempts && previousCount == 0; i++) {
                ((JavascriptExecutor) driver).executeScript("window.scrollBy(0, 700);");

                // capture final snapshot for lambda
                final int before = previousCount;

                // wait until price count increases compared to the snapshot
                new WebDriverWait(driver, Duration.ofSeconds(3))
                        .until(d -> collectAllPrices().size() > before);

                // update mutable var after wait
                previousCount = collectAllPrices().size();
            }
        } catch (Exception ignored) {}

        List<Integer> prices = collectAllPrices();
        if (prices.isEmpty()) {
            throw new NoSuchElementException("No price elements were found on the results page.");
        }

        int min = prices.stream().min(Integer::compareTo).orElseThrow();
        log.info("Cheapest flight price: ₹{}", min);
        return min;
    }
}
            


    
