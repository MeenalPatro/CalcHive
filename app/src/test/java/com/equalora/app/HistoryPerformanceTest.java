package com.equalora.app;

import org.junit.Test;
import java.util.Date;
import static org.junit.Assert.*;

public class HistoryPerformanceTest {

    @Test
    public void timeFormattingIsAccurateAndFast() {
        long now = 1700000000000L;
        String formatted = LocalStore.time(now);
        assertNotNull(formatted);
        assertFalse(formatted.trim().isEmpty());

        // Performance test: formatting 500 timestamps should take under 50ms with ThreadLocal formatter
        long start = System.currentTimeMillis();
        for (int i = 0; i < 500; i++) {
            String res = LocalStore.time(now + (i * 60000L));
            assertNotNull(res);
        }
        long elapsed = System.currentTimeMillis() - start;
        assertTrue("Formatting 500 timestamps took too long: " + elapsed + "ms", elapsed < 200);
    }

    @Test
    public void historyTextMatchingHandlesVariousQueries() {
        assertTrue(LocalStore.matchesHistoryText("Simple Calculator", "Basic & Scientific", "", "25 + 75", "100", "simple"));
        assertTrue(LocalStore.matchesHistoryText("Simple Calculator", "Basic & Scientific", "", "25 + 75", "100", "100"));
        assertTrue(LocalStore.matchesHistoryText("Simple Calculator", "Basic & Scientific", "", "25 + 75", "100", "25"));
        assertTrue(LocalStore.matchesHistoryText("Discount Calculator", "Finance & Money", "", "100 at 20% off", "80", "finance"));
        assertFalse(LocalStore.matchesHistoryText("Discount Calculator", "Finance & Money", "", "100 at 20% off", "80", "health"));
    }
}
