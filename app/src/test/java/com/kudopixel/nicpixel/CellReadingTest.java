package com.kudopixel.nicpixel;
import org.junit.Test;
import static org.junit.Assert.*;
public class CellReadingTest {
 @Test public void unavailableValuesUseDash() { assertEquals("—", CellReading.value(Integer.MAX_VALUE)); assertEquals("—", CellReading.value(Long.MAX_VALUE)); }
 @Test public void normalValuesArePreserved() { assertEquals("-95", CellReading.value(-95)); }
}
