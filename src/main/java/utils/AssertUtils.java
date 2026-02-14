package utils;
import static org.testng.Assert.*;

import org.openqa.selenium.*;

public class AssertUtils {
	
	// src/test/java/utils/AssertUtils.java
	
	

	
	    private AssertUtils() {}

	    public static void assertPricePositive(int price, String ctx) {
	        assertTrue(price > 0, "Expected positive price for " + ctx + " but was: " + price);
	    }

	    public static void assertVisible(WebDriver driver, By by, String name) {
	        boolean visible = driver.findElements(by).stream().anyMatch(WebElement::isDisplayed);
	        assertTrue(visible, "Expected visible element: " + name + " (" + by + ")");
	    }

	    public static void assertUrlContains(WebDriver driver, String token) {
	        assertTrue(driver.getCurrentUrl().contains(token),
	            "URL should contain '" + token + "', was: " + driver.getCurrentUrl());
	    }
	}


