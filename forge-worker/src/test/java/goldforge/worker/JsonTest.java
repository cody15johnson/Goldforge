package goldforge.worker;

import static org.testng.Assert.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.testng.annotations.Test;

/**
 * Tests for the dependency-free JSON serializer used by the worker result document.
 */
public class JsonTest {
    @Test
    public void serializesStructuredValues() {
        final Map<String, Object> map = new LinkedHashMap<>();
        map.put("null", null);
        map.put("bool", true);
        map.put("number", 42);
        map.put("list", List.of("a", 1, false));
        assertEquals(Json.stringify(map), "{\"null\":null,\"bool\":true,\"number\":42,\"list\":[\"a\",1,false]}");
    }

    @Test
    public void escapesStringsForValidJson() {
        final String value = "quote\" slash\\ newline\n tab\t control\u0001";
        assertEquals(Json.stringify(value), "\"quote\\\" slash\\\\ newline\\n tab\\t control\\u0001\"");
    }
}
