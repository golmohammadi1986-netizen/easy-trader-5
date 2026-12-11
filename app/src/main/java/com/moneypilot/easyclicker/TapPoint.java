package com.moneypilot.easyclicker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A user-entered point in physical display pixels. */
public final class TapPoint {
    public final int x;
    public final int y;

    public TapPoint(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public static List<TapPoint> parse(String input, int screenWidth, int screenHeight) {
        if (input == null || input.trim().isEmpty()) {
            throw new IllegalArgumentException("حداقل یک مختصات وارد کن.");
        }
        if (screenWidth <= 0 || screenHeight <= 0) {
            throw new IllegalArgumentException("ابعاد نمایشگر قابل تشخیص نیست.");
        }
        String normalized = normalizeDigits(input).replace('،', ',').replace('؛', ';');
        String[] rows = normalized.trim().split("[;\\n\\r]+");
        List<TapPoint> points = new ArrayList<>();
        for (String row : rows) {
            String item = row.trim();
            if (item.isEmpty()) continue;
            String[] pair = item.split(",", -1);
            if (pair.length != 2) {
                throw new IllegalArgumentException("فرمت هر نقطه باید x,y باشد؛ نقاط را با ; یا خط جدید جدا کن.");
            }
            final int x;
            final int y;
            try {
                x = Integer.parseInt(pair[0].trim());
                y = Integer.parseInt(pair[1].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("مختصات باید عدد صحیح باشند.");
            }
            if (x < 0 || y < 0) throw new IllegalArgumentException("مختصات نمی‌تواند منفی باشد.");
            if (x >= screenWidth || y >= screenHeight) {
                throw new IllegalArgumentException("نقطه " + x + "," + y + " خارج از محدوده نمایشگر "
                        + screenWidth + "×" + screenHeight + " است.");
            }
            points.add(new TapPoint(x, y));
            if (points.size() > 20) throw new IllegalArgumentException("حداکثر ۲۰ نقطه می‌توانی تعریف کنی.");
        }
        if (points.isEmpty()) throw new IllegalArgumentException("حداقل یک مختصات وارد کن.");
        return Collections.unmodifiableList(points);
    }

    static String normalizeDigits(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= '۰' && c <= '۹') out.append((char) ('0' + (c - '۰')));
            else if (c >= '٠' && c <= '٩') out.append((char) ('0' + (c - '٠')));
            else out.append(c);
        }
        return out.toString();
    }
}
