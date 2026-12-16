package com.smartpark.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JsonRequestUtilTest {

    @Test
    void parsesFacilityJsonObject() {
        String json = "{\"name\":\"Central Garage\",\"latitude\":12.9716,\"is24Hours\":true,\"operatingHours\":{\"mon\":\"24h\"}}";
        Map<String, Object> map = JsonRequestUtil.parseJsonObject(json);

        assertEquals("Central Garage", JsonRequestUtil.getString(map, "name"));
        assertEquals(new BigDecimal("12.9716"), JsonRequestUtil.getBigDecimal(map, "latitude"));
        assertEquals(Boolean.TRUE, JsonRequestUtil.getBoolean(map, "is24Hours"));
        assertEquals("{\"mon\":\"24h\"}", map.get("operatingHours"));
    }

    @Test
    void rejectsBlankOrMalformedJson() {
        assertThrows(IllegalArgumentException.class, () -> JsonRequestUtil.parseJsonObject(""));
        assertThrows(IllegalArgumentException.class, () -> JsonRequestUtil.parseJsonObject("{bad"));
    }
}
