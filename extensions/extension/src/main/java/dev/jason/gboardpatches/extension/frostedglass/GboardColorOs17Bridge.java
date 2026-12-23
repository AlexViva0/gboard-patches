package dev.jason.gboardpatches.extension.frostedglass;

import android.content.Context;
import dev.jason.gboardpatches.extension.flagsettings.GboardFlagRuntimeContext;
import java.lang.reflect.Method;

/** Detects the optional ColorOS 17 UI patch, which owns the panel glass while it is enabled. */
final class GboardColorOs17Bridge {
    private static final Method OWNS_GLASS = resolve();

    private GboardColorOs17Bridge() {}

    private static Method resolve() {
        try {
            return Class.forName("dev.coloros17.gboard.extension.theme.ColorOs17Prefs")
                    .getMethod("ownsKeyboardGlass", Context.class);
        } catch (Throwable notIncluded) {
            return null;
        }
    }

    static boolean ownsKeyboardGlass() {
        if (OWNS_GLASS == null) return false;
        try {
            return Boolean.TRUE.equals(
                    OWNS_GLASS.invoke(null, GboardFlagRuntimeContext.resolveContext()));
        } catch (Throwable ignored) {
            return false;
        }
    }
}
