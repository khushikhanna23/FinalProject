package utils;

	import org.openqa.selenium.OutputType;
	import org.openqa.selenium.TakesScreenshot;
	import org.openqa.selenium.WebDriver;

	/**
	 * Returns screenshot bytes for Allure attachment.
	 */
	public class ScreenshotUtils {

	    private ScreenshotUtils() {}

	    public static byte[] takeScreenshotAsBytes(WebDriver driver) {
	        return ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
	    }
	

}
