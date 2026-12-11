package com.moneypilot.easyclicker;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class TapPointTest {
    @Test public void parsesSemicolonAndNewlineSeparatedPoints() {
        List<TapPoint> points = TapPoint.parse("10,20; 30,40\n50,60", 100, 100);
        assertEquals(3, points.size());
        assertEquals(10, points.get(0).x);
        assertEquals(40, points.get(1).y);
        assertEquals(50, points.get(2).x);
    }

    @Test public void acceptsPersianAndArabicIndicDigits() {
        List<TapPoint> points = TapPoint.parse("۱۰،۲۰؛ ٣٠,٤٠", 100, 100);
        assertEquals(2, points.size());
        assertEquals(10, points.get(0).x);
        assertEquals(40, points.get(1).y);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsPointOutsideScreen() {
        TapPoint.parse("100,20", 100, 100);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNegativePoint() {
        TapPoint.parse("-1,20", 100, 100);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsMalformedPoint() {
        TapPoint.parse("10;20", 100, 100);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsMoreThanTwentyPoints() {
        StringBuilder input = new StringBuilder();
        for (int i = 0; i < 21; i++) {
            if (i > 0) input.append(';');
            input.append("1,1");
        }
        TapPoint.parse(input.toString(), 100, 100);
    }
}
