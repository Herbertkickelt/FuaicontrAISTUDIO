package com.fullaicontr;

import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import java.util.List;

/** TalkBack, keyboard focus order, 48dp touch targets, and WCAG 2.1 contrast helpers (g28-accessibility). */
public final class AccessibilityHelper {
    private AccessibilityHelper() { }

    /** Configures an Android View with TalkBack description, heading role, focusability, and min 48dp height. */
    public static void configureInteractive(View view, String contentDescription, boolean isHeading) {
        if (view == null) return;
        if (contentDescription != null && !contentDescription.trim().isEmpty()) {
            view.setContentDescription(contentDescription.trim());
        }
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        if (Build.VERSION.SDK_INT >= 28) {
            view.setAccessibilityHeading(isHeading);
        }
        if (!isHeading) {
            view.setFocusable(true);
            float density = view.getResources() != null && view.getResources().getDisplayMetrics() != null
                    ? view.getResources().getDisplayMetrics().density : 1.0f;
            int minTouchPx = Math.round(48f * Math.max(1.0f, density));
            if (view.getMinimumHeight() < minTouchPx) {
                view.setMinimumHeight(minTouchPx);
            }
        }
    }

    /** Links sequential views cleanly for hardware keyboard / DPAD Tab navigation. */
    public static void bindHorizontalFocusOrder(List<? extends View> views) {
        if (views == null || views.size() < 2) return;
        for (View v : views) {
            if (v != null && v.getId() == View.NO_ID) {
                v.setId(View.generateViewId());
            }
        }
        for (int i = 0; i < views.size(); i++) {
            View cur = views.get(i);
            if (cur == null) continue;
            View prev = i > 0 ? views.get(i - 1) : null;
            View next = i + 1 < views.size() ? views.get(i + 1) : null;
            if (prev != null) cur.setNextFocusLeftId(prev.getId());
            if (next != null) {
                cur.setNextFocusRightId(next.getId());
                cur.setNextFocusForwardId(next.getId());
            }
        }
    }

    /** Walks a ViewGroup row and binds focus order across all clickable/focusable children. */
    public static void bindRowAccessibility(ViewGroup row) {
        if (row == null) return;
        java.util.List<View> items = new java.util.ArrayList<>();
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (child.isClickable() || child.isFocusable()) {
                CharSequence desc = child.getContentDescription();
                configureInteractive(child, desc == null ? null : desc.toString(), false);
                items.add(child);
            }
        }
        bindHorizontalFocusOrder(items);
    }

    /** WCAG 2.1 contrast ratio in [1.0 .. 21.0] for 0xAARRGGBB / 0xRRGGBB colors. */
    public static double contrastRatio(int foregroundArgb, int backgroundArgb) {
        double l1 = relativeLuminance(foregroundArgb);
        double l2 = relativeLuminance(backgroundArgb);
        double lighter = Math.max(l1, l2);
        double darker = Math.min(l1, l2);
        return (lighter + 0.05) / (darker + 0.05);
    }

    public static boolean meetsWcagAa(int foregroundArgb, int backgroundArgb, boolean largeText) {
        return contrastRatio(foregroundArgb, backgroundArgb) >= (largeText ? 3.0 : 4.5);
    }

    private static double relativeLuminance(int argb) {
        double r = linearChannel(((argb >> 16) & 0xFF) / 255.0);
        double g = linearChannel(((argb >> 8) & 0xFF) / 255.0);
        double b = linearChannel((argb & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearChannel(double srgb) {
        return srgb <= 0.03928 ? srgb / 12.92 : Math.pow((srgb + 0.055) / 1.055, 2.4);
    }
}
