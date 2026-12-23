package dev.coloros17.gboard.extension.blur;

import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Samsung One UI blur backend. One UI disables AOSP cross-window blur, but exposes its own
 * compositor blur through {@code View.semSetBlurInfo(SemBlurInfo)} in BLUR_MODE_WINDOW.
 * The view still draws its own translucent panel tint on top.
 */
final class ColorOs17SamsungBlur {
    private static final String TAG = "ColorOs17Blur";

    private static final String BLUR_DRAWABLE_CLASS =
            "com.android.internal.graphics.drawable.BackgroundBlurDrawable";
    private static volatile Boolean available;
    private static Constructor<?> builderConstructor;
    private static Method setRadius;
    private static Method setBackgroundColor;
    private static Method setCornerRadii;
    private static Method build;
    private static Method semSetBlurInfo;
    private static int windowMode;

    private ColorOs17SamsungBlur() {
    }

    static boolean isAvailable() {
        Boolean cached = available;
        if (cached != null) return cached;
        synchronized (ColorOs17SamsungBlur.class) {
            if (available != null) return available;
            boolean result;
            try {
                Class<?> info = Class.forName("android.view.SemBlurInfo");
                Class<?> builder = Class.forName("android.view.SemBlurInfo$Builder");
                windowMode = info.getField("BLUR_MODE_WINDOW").getInt(null);
                builderConstructor = builder.getDeclaredConstructor(int.class);
                builderConstructor.setAccessible(true);
                setRadius = builder.getMethod("setRadius", int.class);
                setBackgroundColor = builder.getMethod("setBackgroundColor", int.class);
                setCornerRadii = builder.getMethod("setBackgroundCornerRadius",
                        float.class, float.class, float.class, float.class);
                build = builder.getMethod("build");
                semSetBlurInfo = View.class.getMethod("semSetBlurInfo", info);
                result = true;
            } catch (Throwable unavailable) {
                result = false;
            }
            available = result;
            return result;
        }
    }

    static boolean apply(View view, int radiusPx, float topRadius, float bottomRadius,
            int tint) {
        if (view == null || radiusPx <= 0 || !isAvailable()) return false;
        try {
            Object builder = builderConstructor.newInstance(windowMode);
            setRadius.invoke(builder, radiusPx);
            setBackgroundColor.invoke(builder, tint);
            // Order: top-left, top-right, bottom-left, bottom-right.
            setCornerRadii.invoke(builder, topRadius, topRadius, bottomRadius, bottomRadius);
            semSetBlurInfo.invoke(view, build.invoke(builder));
            view.invalidate();
            return true;
        } catch (Throwable failure) {
            Log.w(TAG, "Samsung blur rejected", failure);
            return false;
        }
    }

    /**
     * In window mode One UI installs its own drawable as the view background. The blur exists
     * only while that drawable stays there, so anything that replaces it also ends the blur.
     */
    static boolean isBlurBackground(Drawable background) {
        return background != null && BLUR_DRAWABLE_CLASS.equals(background.getClass().getName());
    }

    static void clear(View view) {
        if (view == null || !isAvailable()) return;
        try {
            semSetBlurInfo.invoke(view, (Object) null);
            view.invalidate();
        } catch (Throwable ignored) {
            // Cleanup must not escape a draw or lifecycle callback.
        }
    }
}
