package utils;


	import org.openqa.selenium.*;
	import org.openqa.selenium.support.ui.ExpectedCondition;
	import org.openqa.selenium.support.ui.ExpectedConditions;
	import org.openqa.selenium.support.ui.WebDriverWait;

	import java.time.Duration;

	/**
	 * Reusable explicit wait helpers. No Thread.sleep used anywhere.
	 */
	public class WaitUtils {

	    private WaitUtils() {}

	    public static WebElement waitForVisible(WebDriver driver, By locator, long seconds) {
	        return new WebDriverWait(driver, Duration.ofSeconds(seconds))
	                .until(ExpectedConditions.visibilityOfElementLocated(locator));
	    }

	    public static WebElement waitForClickable(WebDriver driver, By locator, long seconds) {
	        return new WebDriverWait(driver, Duration.ofSeconds(seconds))
	                .until(ExpectedConditions.elementToBeClickable(locator));
	    }

	    public static boolean waitForInvisibility(WebDriver driver, By locator, long seconds) {
	        return new WebDriverWait(driver, Duration.ofSeconds(seconds))
	                .until(ExpectedConditions.invisibilityOfElementLocated(locator));
	    }

	    public static WebElement waitForPresence(WebDriver driver, By locator, long seconds) {
	        return new WebDriverWait(driver, Duration.ofSeconds(seconds))
	                .until(ExpectedConditions.presenceOfElementLocated(locator));
	    }

	    public static void waitForPageReady(WebDriver driver, long seconds) {
	        new WebDriverWait(driver, Duration.ofSeconds(seconds))
	                .until((ExpectedCondition<Boolean>) d ->
	                        ((JavascriptExecutor) d).executeScript("return document.readyState").equals("complete"));
	    }
	
}
