package utils;


	


	import org.apache.logging.log4j.LogManager;
	import org.apache.logging.log4j.Logger;

	import java.io.FileInputStream;
	import java.io.InputStream;
	import java.util.Properties;

	/**
	 * Loads properties from src/test/resources/config/data.properties
	 * System properties override file properties if provided.
	 */
	public class ConfigReader {

	    private static final Logger log = LogManager.getLogger(ConfigReader.class);
	    private static Properties props;

	    private ConfigReader() {}

	    public static Properties getProperties() {
	        if (props != null) return props;
	        props = new Properties();

	        String defaultPath = "src/test/resources/config/data.properties";
	        String path = System.getProperty("config.path", defaultPath);

	        try (InputStream is = new FileInputStream(path)) {
	            props.load(is);
	            log.info("Loaded configuration from {}", path);
	        } catch (Exception e) {
	            log.warn("Could not load properties from {}. Will use defaults & System properties. Cause: {}", path, e.getMessage());
	        }

	        // System properties override (e.g., -Dbrowser=chrome)
	        System.getProperties().forEach((k, v) -> props.setProperty(k.toString(), v.toString()));
	        return props;
	    }
	}


