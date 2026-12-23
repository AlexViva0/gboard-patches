package dev.jason.gboardpatches.extension.frostedglass;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Samsung One UI real-time blur backend.
 *
 * <p>One UI ships with AOSP cross-window blur disabled
 * ({@code ro.surface_flinger.supports_background_blur} unset), so
 * {@code WindowManager.isCrossWindowBlurEnabled()} is false and the AOSP paths only make the
 * keyboard transparent. One UI exposes its own compositor blur through
 * {@code View.semSetBlurInfo(SemBlurInfo)} with {@code SemBlurInfo.BLUR_MODE_WINDOW}, which
 * blurs whatever is behind the view's bounds. It replaces the view background with its own
 * drawable, so the theme color travels as that drawable's tint. Never lower the drawable's
 * alpha: One UI then mixes the blur with the sharp content behind it.
 */
final class GboardSamsungBlur {
    private static final String TAG = "GboardPatchesBlur";
    private static final String BLUR_INFO_CLASS = "android.view.SemBlurInfo";
    private static final String BUILDER_CLASS = "android.view.SemBlurInfo$Builder";

    private static final String BLUR_DRAWABLE_CLASS =
            "com.android.internal.graphics.drawable.BackgroundBlurDrawable";
    private static volatile Boolean available;
    private static Class<?> blurInfoClass;
    private static Constructor<?> builderConstructor;
    private static Method setRadius;
    private static Method setBackgroundColor;
    private static Method setCornerRadii;
    private static Method build;
    private static Method semSetBlurInfo;
    private static int windowMode;

    private GboardSamsungBlur() {
    }

    /** True when this device exposes One UI's SemBlurInfo window blur. */
    static boolean isAvailable() {
        Boolean cached = available;
        if (cached != null) return cached;
        synchronized (GboardSamsungBlur.class) {
            if (available != null) return available;
            boolean result;
            try {
                blurInfoClass = Class.forName(BLUR_INFO_CLASS);
                windowMode = blurInfoClass.getField("BLUR_MODE_WINDOW").getInt(null);
                Class<?> builderClass = Class.forName(BUILDER_CLASS);
                builderConstructor = builderClass.getDeclaredConstructor(int.class);
                builderConstructor.setAccessible(true);
                setRadius = builderClass.getMethod("setRadius", int.class);
                setBackgroundColor = builderClass.getMethod("setBackgroundColor", int.class);
                setCornerRadii = builderClass.getMethod("setBackgroundCornerRadius",
                        float.class, float.class, float.class, float.class);
                build = builderClass.getMethod("build");
                semSetBlurInfo = View.class.getMethod("semSetBlurInfo", blurInfoClass);
                result = true;
            } catch (Throwable unavailable) {
                result = false;
            }
            available = result;
            Log.i(TAG, "Samsung SemBlurInfo backend " + (result ? "available" : "unavailable"));
            return result;
        }
    }

    /**
     * Applies a window blur clipped to {@code shape} behind {@code view}.
     *
     * @return False if the backend is unavailable or rejected the request.
     */
    static boolean apply(View view, int radiusPx, GboardFrostedGlassShape shape, int tint) {
        if (view == null || shape == null || radiusPx <= 0 || !isAvailable()) return false;
        try {
            Object builder = builderConstructor.newInstance(windowMode);
            setRadius.invoke(builder, radiusPx);
            setBackgroundColor.invoke(builder, tint);
            setCornerRadii.invoke(builder, shape.topLeft, shape.topRight,
                    shape.bottomLeft, shape.bottomRight);
            semSetBlurInfo.invoke(view, build.invoke(builder));
            view.invalidate();
            return true;
        } catch (Throwable failure) {
            Log.w(TAG, "Samsung blur unavailable: " + failure.getClass().getSimpleName(), failure);
            return false;
        }
    }

    /** The color, opacity included, that {@code theme} paints at the center of the panel. */
    static int tintOf(Drawable theme, int width, int height) {
        if (theme == null || width <= 0 || height <= 0) return Color.TRANSPARENT;
        Rect bounds = theme.copyBounds();
        try {
            Bitmap pixel = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(pixel);
            canvas.translate(-width / 2f, -height / 2f);
            theme.setBounds(0, 0, width, height);
            theme.draw(canvas);
            return pixel.getPixel(0, 0);
        } catch (Throwable unsupported) {
            return Color.TRANSPARENT;
        } finally {
            theme.setBounds(bounds);
        }
    }

    /**
     * In window mode One UI installs its own drawable as the view background. The blur exists
     * only while that drawable stays there, so anything that replaces it also ends the blur.
     */
    static boolean isBlurBackground(Drawable background) {
        return background != null && BLUR_DRAWABLE_CLASS.equals(background.getClass().getName());
    }

    /** Removes a blur set by {@link #apply}. Never throws. */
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
