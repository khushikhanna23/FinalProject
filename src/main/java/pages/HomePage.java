package pages;

import io.qameta.allure.Allure;
import io.qameta.allure.Step;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

import java.time.Duration;
import java.util.List;

/**
 * MakeMyTrip Home Page Object
 * - Robust From/To city selection (keyboard-driven; avoids clear())
 * - Resilient autosuggest handling (multiple locators + keyboard fallback)
 * - Cheapest departure date selection and print
 * - Explicit waits only; JS click fallback when intercepted
 */
public class HomePage {

    private final WebDriver driver;
    private final WebDriverWait wait;
    private static final Logger log = LogManager.getLogger(HomePage.class);

    public HomePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(25));
    }

    // =======================
    // Locators
    // =======================

    // Tabs / navigation
    private final By flightsTab = By.cssSelector("li[data-cy='menu_Flights'], a[href*='flights']");

    // From/To triggers
    private final By fromCityButton = By.id("fromCity");
    private final By fromCityLabel  = By.xpath("//label[@for='fromCity']");
    private final By toCityButton   = By.id("toCity");
    private final By toCityLabel    = By.xpath("//label[@for='toCity']");

    // Suggestions (covering multiple DOM variants)
    private final By suggUlReact      = By.cssSelector("ul.react-autosuggest__suggestions-list");
    private final By suggContainer    = By.cssSelector("div.react-autosuggest__suggestions-container");
    private final By suggRoleListbox  = By.cssSelector("div[role='listbox'], ul[role='listbox']");

    // Date / Calendar / Search
    private final By departureLabel       = By.xpath("//label[@for='departure']");
    private final By calendarDayContainer = By.xpath("//div[contains(@class,'DayPicker-Day')]");
    private final By dayFare              = By.xpath(".//p[contains(@class,'todayPrice')]");
    private final By searchPrimaryBtn     = By.cssSelector("a.primaryBtn, button.primaryBtn");

    // Overlays / popups
    private final By loginClose        = By.cssSelector("span[role='presentation']");
    private final By genericPopupClose = By.xpath("//span[@class='commonModal_close']");
    private final By overlays          = By.cssSelector("div[class*='overlay'], div.nmSplashOverlay, div.loginOverlay");

    // =======================
    // Generic wait helpers
    // =======================
    private WebElement waitVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    private WebElement waitClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    private void safeClick(WebElement el) {
        try {
            el.click();
        } catch (ElementClickInterceptedException e) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
        }
    }

    private void safeClick(By locator) {
        WebElement el = waitClickable(locator);
        safeClick(el);
    }

    // =======================
    // Overlay / tab helpers
    // =======================
    private void dismissOverlaysIfAny() {
        // Close login modal (X) if present
        try {
            List<WebElement> closes = driver.findElements(loginClose);
            if (!closes.isEmpty()) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", closes.get(0));
                log.debug("Closed login modal via role='presentation' span.");
            }
        } catch (Exception ignored) {}

        // Close generic popup if present
        try {
            List<WebElement> commons = driver.findElements(genericPopupClose);
            if (!commons.isEmpty()) {
                commons.get(0).click();
                log.debug("Closed generic popup.");
            }
        } catch (Exception ignored) {}

        // Wait for any overlay to disappear briefly
        try {
            new WebDriverWait(driver, Duration.ofSeconds(5))
                .until(ExpectedConditions.invisibilityOfElementLocated(overlays));
        } catch (Exception ignored) {}
    }
    
    public static void switchToNewWindowIfAny(WebDriver driver, long timeoutSeconds) {
        String current = driver.getWindowHandle();
        long end = System.currentTimeMillis() + timeoutSeconds * 1000;
        while (System.currentTimeMillis() < end) {
            for (String h : driver.getWindowHandles()) {
                if (!h.equals(current)) {
                    driver.switchTo().window(h);
                    return;
                }
            }
            try { Thread.sleep(200); } catch (InterruptedException ignored) {}
        }
    }


    private void ensureFlightsTab() {
        try {
            List<WebElement> tabs = driver.findElements(flightsTab);
            if (!tabs.isEmpty()) {
                WebElement tab = tabs.get(0);
                if (tab.isDisplayed()) {
                    try { tab.click(); }
                    catch (Exception e) {
                        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", tab);
                    }
                    log.debug("Ensured Flights tab is active.");
                }
            }
        } catch (Exception ignored) {}
    }
    
    @SuppressWarnings("unused")
	private void switchToResultsWindow(WebDriver driver, long timeoutSeconds) {
        String current = driver.getWindowHandle();
        long end = System.currentTimeMillis() + timeoutSeconds * 1000L;

        while (System.currentTimeMillis() < end) {
            for (String handle : driver.getWindowHandles()) {
                if (!handle.equals(current)) {
                    driver.switchTo().window(handle);
                    return;
                }
            }
            try { Thread.onSpinWait(); } catch (Exception ignored) {}
        }
        // If no new window, stay on current (some builds open in same tab)
    }

    // =======================
    // Input resolvers & smart typing
    // =======================

    /** Type text reliably into inputs that may be readonly/masked by the UI. Avoids clear(). */
    /** Type text reliably into inputs that may be readonly/masked by the UI. Avoids clear(). */
    /** Type text reliably into inputs that may be readonly/masked by the UI. Avoids clear(). */
    private void typeSmart(WebElement input, String text) {
        // Try keyboard: click, select-all, then type
        try {
            input.click();
            input.sendKeys(Keys.chord(Keys.CONTROL, "a")); // works on Windows/Linux
            input.sendKeys(text);
            return;
        } catch (InvalidElementStateException e) {
            // fall through to JS fallback below
        } catch (Exception ignored) {
            // if anything else occurs here, proceed to JS fallback
        }

        // Fallback: JS set value + dispatch events to trigger autosuggest
        
        	try {
        	    input.click();
        	    input.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        	    input.sendKeys(text);
        	    return;
        	} catch (WebDriverException e) {
        	    // One broad catch for any Selenium input problems, then JS fallback.
        	}
    }
    
                
    /** Locate the 'From' input textbox robustly (avoid readonly mirrors). */
    private WebElement resolveFromInput() {
        By[] candidates = new By[] {
            By.cssSelector("input[placeholder='From']:not([readonly])"),
            By.cssSelector("input[aria-label='From']:not([readonly])"),
            By.xpath("//label[@for='fromCity']/following::input[@type='text' and not(@readonly)][1]"),
            By.cssSelector("div.react-autosuggest__container input[type='text']:not([readonly])"),
            By.cssSelector("div[role='combobox'] input[type='text']:not([readonly])"),
            By.cssSelector("input[id*='react-autowhatever'][type='text']:not([readonly])")
        };

        long end = System.currentTimeMillis() + 8000;
        while (System.currentTimeMillis() < end) {
            for (By by : candidates) {
                try {
                    for (WebElement el : driver.findElements(by)) {
                        if (el.isDisplayed() && el.isEnabled()) return el;
                    }
                } catch (Exception ignored) {}
            }
            // Fallback: active element is often the real editable field
            try {
                WebElement active = driver.switchTo().activeElement();
                if ("input".equalsIgnoreCase(active.getTagName()) &&
                    active.isEnabled() &&
                    !"true".equalsIgnoreCase(active.getAttribute("readonly"))) {
                    String ph = (active.getAttribute("placeholder") + "").toLowerCase();
                    String al = (active.getAttribute("aria-label") + "").toLowerCase();
                    if (ph.contains("from") || al.contains("from") || active.isDisplayed()) {
                        return active;
                    }
                }
            } catch (Exception ignored) {}
            try { Thread.onSpinWait(); } catch (Exception ignored) {}
        }
        throw new TimeoutException("Failed to resolve 'From' input textbox via known selectors.");
    }

    /** Locate the 'To' input textbox robustly (avoid readonly mirrors). */
    private WebElement resolveToInput() {
        By[] candidates = new By[] {
            By.cssSelector("input[placeholder='To']:not([readonly])"),
            By.cssSelector("input[aria-label='To']:not([readonly])"),
            By.xpath("//label[@for='toCity']/following::input[@type='text' and not(@readonly)][1]"),
            By.cssSelector("div.react-autosuggest__container input[type='text']:not([readonly])"),
            By.cssSelector("div[role='combobox'] input[type='text']:not([readonly])"),
            By.cssSelector("input[id*='react-autowhatever'][type='text']:not([readonly])")
        };

        long end = System.currentTimeMillis() + 8000;
        while (System.currentTimeMillis() < end) {
            for (By by : candidates) {
                try {
                    for (WebElement el : driver.findElements(by)) {
                        if (el.isDisplayed() && el.isEnabled()) return el;
                    }
                } catch (Exception ignored) {}
            }
            try {
                WebElement active = driver.switchTo().activeElement();
                if ("input".equalsIgnoreCase(active.getTagName()) &&
                    active.isEnabled() &&
                    !"true".equalsIgnoreCase(active.getAttribute("readonly"))) {
                    String ph = (active.getAttribute("placeholder") + "").toLowerCase();
                    String al = (active.getAttribute("aria-label") + "").toLowerCase();
                    if (ph.contains("to") || al.contains("to") || active.isDisplayed()) {
                        return active;
                    }
                }
            } catch (Exception ignored) {}
            try { Thread.onSpinWait(); } catch (Exception ignored) {}
        }
        throw new TimeoutException("Failed to resolve 'To' input textbox via known selectors.");
    }

    /** Try to open From picker and ensure input is resolvable. */
    private void openFromPicker() {
        dismissOverlaysIfAny();
        ensureFlightsTab();

        boolean opened = false;
        try { safeClick(fromCityButton); opened = true; } catch (Exception ignored) {}
        if (!opened) { try { safeClick(fromCityLabel); opened = true; } catch (Exception ignored) {} }

        if (!opened) {
            try { driver.findElement(By.tagName("body")).click(); } catch (Exception ignored) {}
            try { safeClick(fromCityButton); opened = true; } catch (Exception ignored) {}
        }

        // Ensure input can be resolved
        try { resolveFromInput(); }
        catch (TimeoutException e) {
            try { safeClick(fromCityLabel); } catch (Exception ignored) {}
            resolveFromInput();
        }
    }

    /** Try to open To picker and ensure input is resolvable. */
    private void openToPicker() {
        dismissOverlaysIfAny();
        ensureFlightsTab();

        boolean opened = false;
        try { safeClick(toCityButton); opened = true; } catch (Exception ignored) {}
        if (!opened) { try { safeClick(toCityLabel); opened = true; } catch (Exception ignored) {} }

        if (!opened) {
            try { driver.findElement(By.tagName("body")).click(); } catch (Exception ignored) {}
            try { safeClick(toCityButton); opened = true; } catch (Exception ignored) {}
        }

        // Ensure input can be resolved
        try { resolveToInput(); }
        catch (TimeoutException e) {
            try { safeClick(toCityLabel); } catch (Exception ignored) {}
            resolveToInput();
        }
    }

    /** Wait briefly for any known suggestions container; else nudge with arrow keys. */
    private void waitForSuggestionsOrNudge(WebElement input, int seconds) {
        long end = System.currentTimeMillis() + seconds * 1000L;
        By[] containers = new By[] {suggUlReact, suggContainer, suggRoleListbox};

        while (System.currentTimeMillis() < end) {
            for (By by : containers) {
                List<WebElement> els = driver.findElements(by);
                for (WebElement el : els) {
                    if (el.isDisplayed() && el.getSize().height > 0) {
                        // suggestions visible
                        return;
                    }
                }
            }
            // nudge UI to trigger suggestions
            try {
                input.sendKeys(Keys.ARROW_DOWN);
                input.sendKeys(Keys.ARROW_UP);
            } catch (Exception ignored) {}
            try { Thread.onSpinWait(); } catch (Exception ignored) {}
        }
        // If not visible, we still proceed with DOWN+ENTER fallback
        log.debug("Suggestions not visibly rendered; proceeding with keyboard fallback.");
    }

    // =======================
    // Public actions
    // =======================

    @Step("Close login popup (if present)")
    public void closeLoginPopup() {
        dismissOverlaysIfAny();
        log.info("Login/overlays dismissed if present.");
    }
    
    @Step("Aggressively close/hide all visible popups (login/splash/chatbot)")
    public void closeHandlePopup() {
        WebDriverWait shortWait = new WebDriverWait(driver, Duration.ofSeconds(5));
        JavascriptExecutor js = (JavascriptExecutor) driver;

        // ESC – kuch modals turant dismiss ho jaate
        try { driver.switchTo().activeElement().sendKeys(Keys.ESCAPE); } catch (Exception ignored) {}

        // 1) Common close buttons
        By[] closeButtons = new By[] {
            By.cssSelector("span[role='presentation']"),                 // login X (MMT variant)
            By.cssSelector("span.commonModal_close"),                    // generic modal X
            By.cssSelector("button[aria-label='Close'], [aria-label='close']"),
            By.cssSelector("div.loginModal .modalClose, div[data-cy='modal'] .close"),
            By.cssSelector("div.nmSplashOverlay .close, div.nmSplashOverlay span[role='button']"),
            // chatbot
            By.cssSelector("div[data-cy='chatbot'] [aria-label='Close'], div[class*='chatbot'] [aria-label='Close']"),
            // fallback "×"
            By.xpath("//span[contains(@class,'close') or contains(@class,'Close') or normalize-space()='×']")
        };

        for (By by : closeButtons) {
            try {
                for (WebElement el : driver.findElements(by)) {
                    if (el.isDisplayed() && el.getSize().height > 0) {
                        try { el.click(); }
                        catch (ElementClickInterceptedException e) { js.executeScript("arguments[0].click();", el); }
                    }
                }
            } catch (Exception ignored) {}
        }

        // 2) Hide/remove overlay containers (agar close button na mile)
        String hideScript =
            "var sels=[" +
            " 'div[class*=\"overlay\"]'," +
            " 'div.nmSplashOverlay'," +
            " 'div.loginOverlay'," +
            " 'div.loginModal'," +
            " 'div[role=\"dialog\"], div[aria-modal=\"true\"], div[class*=\"backdrop\"]'," +
            " 'div[class*=\"chat\" i][class*=\"bot\" i], div[id*=\"chat\" i]'" +
            "];" +
            "sels.forEach(s=>document.querySelectorAll(s).forEach(el=>{" +
            " el.style.setProperty('display','none','important');" +
            " el.style.setProperty('visibility','hidden','important');" +
            " el.style.setProperty('pointer-events','none','important');" +
            "}));";
        try { js.executeScript(hideScript); } catch (Exception ignored) {}

        // 3) Chatbot iframe ke andar close try karo
        try {
            List<WebElement> iframes = driver.findElements(By.cssSelector("iframe"));
            for (WebElement f : iframes) {
                try {
                    driver.switchTo().frame(f);
                    for (By by : closeButtons) {
                        List<WebElement> els = driver.findElements(by);
                        for (WebElement el : els) {
                            if (el.isDisplayed()) {
                                try { el.click(); } catch (Exception e) { js.executeScript("arguments[0].click();", el); }
                            }
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    try { driver.switchTo().defaultContent(); } catch (Exception ignored) {}
                }
            }
        } catch (Exception ignored) {}

        // 4) Overlays invisible?
        try {
            shortWait.until(ExpectedConditions.invisibilityOfElementLocated(
                By.cssSelector("div[class*='overlay'], div.nmSplashOverlay, div.loginOverlay, div.loginModal, div[role='dialog']")));
        } catch (Exception ignored) {}

        try { driver.findElement(By.tagName("body")).click(); } catch (Exception ignored) {}

        log.info("closeHandlePopup(): attempted all popup dismissals.");
    }
    
    @Step("Select From city: {city}")
    public void selectFromCity(String city) {
        dismissOverlaysIfAny();
        ensureFlightsTab();

        openFromPicker();
        WebElement input = resolveFromInput();

        // IMPORTANT: do not use input.clear() on MMT autosuggest fields
        typeSmart(input, city);

        // Wait briefly for suggestions; fallback still works
        waitForSuggestionsOrNudge(input, 5);

        // Keyboard selection is the most reliable on MMT
        input.sendKeys(Keys.ARROW_DOWN);
        input.sendKeys(Keys.ENTER);

        log.info("From city selected: {}", city);
    }

    @Step("Select To city: {city}")
    public void selectToCity(String city) {
        dismissOverlaysIfAny();
        ensureFlightsTab();

        openToPicker();
        WebElement input = resolveToInput();

        typeSmart(input, city);
        waitForSuggestionsOrNudge(input, 5);

        input.sendKeys(Keys.ARROW_DOWN);
        input.sendKeys(Keys.ENTER);

        log.info("To city selected: {}", city);
    }

    @Step("Select departure date (aria-label contains): {dayLabelSubstring}")
    public void selectDepartureDate(String dayLabelSubstring) {
        dismissOverlaysIfAny();
        ensureFlightsTab();

        safeClick(departureLabel);
        By dynamic = By.xpath("//div[contains(@aria-label,'" + dayLabelSubstring + "')]");
        safeClick(dynamic);

        log.info("Departure date selected using label substring: {}", dayLabelSubstring);
    }

    /**
     * Opens the calendar, finds the cheapest visible date, clicks it, prints the price, and returns it.
     * @return cheapest price (₹) or -1 if none visible
     */
    @Step("Select cheapest departure date and print the price")
    public int selectCheapestDepartureDateAndPrint() {
        closeHandlePopup();
        ensureFlightsTab();

        // Open calendar
        try { safeClick(departureLabel); }
        catch (Exception e) {
            // If label not clickable, try to click any date input
            try { driver.findElement(By.cssSelector("label[for='departure'], input[id*='departure']")).click(); }
            catch (Exception ignored) {}
        }

        // Scroll calendar area a bit (helps lazy-loaded prices render)
        try {
            ((JavascriptExecutor) driver).executeScript("window.scrollBy(0, 200)");
        } catch (Exception ignored) {}

        List<WebElement> days = driver.findElements(calendarDayContainer);

        int min = Integer.MAX_VALUE;
        WebElement minDay = null;
        for (WebElement day : days) {
            try {
                // Skip disabled/out-of-month
                String cls = day.getAttribute("class") + "";
                if (cls.contains("disabled") || cls.contains("outside")) continue;

                WebElement priceEl = day.findElement(dayFare);
                String digits = priceEl.getText().replaceAll("[^0-9]", "");
                if (!digits.isEmpty()) {
                    int price = Integer.parseInt(digits);
                    if (price < min) {
                        min = price;
                        minDay = day;
                    }
                }
            } catch (NoSuchElementException ignored) {
                // Day without visible price
            } catch (Exception ignored) {}
        }

        if (minDay != null) {
            safeClick(minDay);
            log.info("Cheapest departure selected | Price: ₹{}", min);
        } else {
            log.warn("No prices found in visible calendar. Cannot select cheapest date.");
            min = -1;
        }

        // Gently close calendar
        try { driver.findElement(By.tagName("body")).click(); } catch (Exception ignored) {}

        return min;
    }
    
    @Step("Click Search")
    public void clickSearch() {
        WebElement btn = waitVisible(searchPrimaryBtn);
        try {
            btn.click();
        } catch (ElementClickInterceptedException e) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", btn);
        }
        log.info("Clicked Search.");
    }
    

   
}
