package com.warehouse.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class JsonUtilTest {

    @Test
    void strShouldExtractStringValue() {
        String json = "{\"login\":\"admin\",\"password\":\"p@ss\"}";
        assertEquals("admin", JsonUtil.str(json, "login"));
        assertEquals("p@ss", JsonUtil.str(json, "password"));
    }

    @Test
    void strShouldReturnNullForMissingField() {
        assertNull(JsonUtil.str("{\"a\":1}", "b"));
    }

    @Test
    void numShouldExtractInteger() {
        String json = "{\"quantity\":42,\"price\":-5}";
        assertEquals(42, JsonUtil.num(json, "quantity"));
        assertEquals(-5, JsonUtil.num(json, "price"));
    }

    @Test
    void numShouldNotMatchInsideString() {
        // Значение 42 в кавычках строкой — не числовое поле
        assertNull(JsonUtil.num("{\"a\":\"x42\"}", "a"));
    }

    @Test
    void escapeShouldHandleSpecialChars() {
        assertEquals("a\\\"b", JsonUtil.escape("a\"b"));
        assertEquals("line1\\nline2", JsonUtil.escape("line1\nline2"));
        assertEquals("", JsonUtil.escape(null));
    }
}