package com.p1nero.arc_quest_pokemon_style.client;

import org.arcadia.arc_quest.client.hud.style.HudStylePalette;
import org.arcadia.arc_quest.client.hud.style.api.HudSurfaceTone;

/** Color tokens and contrast adaptation matching the approved Pokémon Day & Rotom Night prototype. */
public record PokemonPalette(
        boolean night,
        int panelTop,
        int panelBottom,
        int glassTop,
        int glassBottom,
        float glassOpacity,
        int cardBg,
        int cardHover,
        int cardSelected,
        int fieldBg,
        int fieldFocus,
        int borderOuter,
        int borderSoft,
        int innerHighlightRgb,
        float panelHighlightAlpha,
        int textMain,
        int textSub,
        int textMuted,
        int btnSecTop,
        int btnSecBottom,
        int btnSecHoverTop,
        int btnSecHoverBottom,
        int btnSecShadow,
        int btnSecText,
        int scrollTrack,
        int watermarkRgb,
        float panelWatermarkAlpha,
        float dialogueWatermarkAlpha,
        int shadowRgb,
        float shadowAlpha,
        float glowAlpha
) {
    public static final int PK_RED = 0xE3350D;
    public static final int PK_RED_LIGHT = 0xF04723;
    public static final int PK_RED_DARK = 0xB52305;
    public static final int PK_YELLOW = 0xFFCB05;
    public static final int PK_BLUE = 0x2A75BB;
    public static final int PK_GREEN = 0x22C55E;
    public static final int PK_GREEN_LIGHT = 0x5CF082;
    public static final int PK_GREEN_DARK = 0x16A34A;
    public static final int PK_DANGER_LIGHT = 0xF43F5E;
    public static final int PK_DANGER_DARK = 0xBE123C;
    public static final int HP_TRACK = 0x1E2636;
    public static final int SPEAKER_CAPSULE = 0x1A2233;

    public static final PokemonPalette DAY = new PokemonPalette(
            false,
            0xFFFFFF,
            0xF4F7FB,
            0xFFFFFF,
            0xF3F7FC,
            0.93f,
            0xFFFFFF,
            0xEEF5FF,
            0xE3EEFD,
            0xE9EEF5,
            0xFFFFFF,
            0x1B2230,
            0xCBD5E1,
            0xFFFFFF,
            0.62f,
            0x1A2233,
            0x45536B,
            0x5A6B82,
            0xFFFFFF,
            0xEFF4FA,
            0xF8FBFF,
            0xE5EEF8,
            0xBDC9DA,
            0x1A2233,
            0xDCE3EE,
            0x1B2230,
            0.054f,
            0.066f,
            0x1B2230,
            0.24f,
            0.085f
    );

    public static final PokemonPalette NIGHT = new PokemonPalette(
            true,
            0x1C273D,
            0x151D2D,
            0x1B263C,
            0x131B2B,
            0.92f,
            0x1F2A3E,
            0x273650,
            0x2C3F5E,
            0x0E1524,
            0x131D31,
            0x090D16,
            0x334563,
            0xFFFFFF,
            0.12f,
            0xF1F5F9,
            0xD0DCF0,
            0xC4D3E8,
            0x26354E,
            0x1D293F,
            0x304362,
            0x253550,
            0x0C121E,
            0xF1F5F9,
            0x0E1524,
            0xFFFFFF,
            0.052f,
            0.064f,
            0x04070D,
            0.48f,
            0.13f
    );

    public static boolean isChromatic(int rgb) {
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 26;
    }

    public static int resolveTheme(int theme) {
        int rgb = theme & 0xFFFFFF;
        return isChromatic(rgb) ? rgb : PK_BLUE;
    }

    public static double luminance(int rgb) {
        return linearChannel((rgb >> 16) & 255) * 0.2126
                + linearChannel((rgb >> 8) & 255) * 0.7152
                + linearChannel(rgb & 255) * 0.0722;
    }

    private static double linearChannel(int value) {
        double s = value / 255.0;
        return s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }

    /** Darkens bright hues for legible text on white Day-mode surfaces while preserving hue identity. */
    public static int darkenForLightSurface(int rgb, double maxLuminance) {
        int cur = rgb & 0xFFFFFF;
        double lum = luminance(cur);
        if (lum <= maxLuminance) return cur;
        float factor = 0.94f;
        for (int step = 0; step < 36 && lum > maxLuminance; step++) {
            cur = HudStylePalette.shade(cur, factor);
            lum = luminance(cur);
        }
        return cur;
    }

    /** Lightens very dark hues for legible text on deep Rotom Night surfaces. */
    public static int lightenForDarkSurface(int rgb, double minLuminance) {
        int cur = rgb & 0xFFFFFF;
        double lum = luminance(cur);
        if (lum >= minLuminance) return cur;
        for (int step = 0; step < 24 && lum < minLuminance; step++) {
            cur = HudStylePalette.mix(cur, 0xFFFFFF, 0.10f);
            lum = luminance(cur);
        }
        return cur;
    }

    public int adaptTextInk(int argb, HudSurfaceTone tone) {
        int alpha = argb & 0xFF000000;
        int rgb = argb & 0xFFFFFF;
        if (tone == HudSurfaceTone.ACCENT) {
            return argb;
        }
        if (tone == HudSurfaceTone.DARK) {
            // Keep light/bright inks verbatim while lifting dim slate hints (e.g. letterbox buttons).
            return luminance(rgb) < 0.24 ? (alpha | lightenForDarkSurface(rgb, 0.30)) : argb;
        }
        if (night) {
            if (!isChromatic(rgb)) {
                int v = ((rgb >> 16) & 255);
                if (v >= 220) return alpha | textMain;
                if (v >= 145) return alpha | textSub;
                if (v >= 55) return alpha | textMuted;
                return argb;
            }
            return alpha | lightenForDarkSurface(rgb, 0.30);
        }
        // Day mode on bright PANEL surface: remap light neutral grays to crisp dark slate ink
        // and deepen pale chromatic inks (yellow, cyan, lime) so contrast stays >= 4.5:1.
        if (!isChromatic(rgb)) {
            int v = ((rgb >> 16) & 255);
            if (v <= 55) return alpha | textMain;
            if (v >= 210) return alpha | textMain;
            if (v >= 135) return alpha | textSub;
            return alpha | textMuted;
        }
        return alpha | darkenForLightSurface(rgb, 0.15);
    }

    public boolean adaptTextShadow(boolean requestedShadow, HudSurfaceTone tone) {
        if (tone == HudSurfaceTone.DARK || tone == HudSurfaceTone.ACCENT) {
            return requestedShadow;
        }
        // Crisp mainline Pokémon UI renders clean unshadowed ink on bright white panels.
        return night && requestedShadow;
    }

    public int adaptDecorationInk(int argb) {
        int a = (argb >>> 24) & 255;
        int rgb = argb & 0xFFFFFF;
        if (a == 0 || isChromatic(rgb)) {
            return argb;
        }
        // Preserve solid black cinematic letterbox bars and explicit dark frames.
        if (rgb == 0 && a >= 200) {
            return argb;
        }
        if (!night) {
            int v = ((rgb >> 16) & 255);
            // Remap translucent white dividers on light Day panels to soft slate strokes.
            if (v >= 190 && a < 180) {
                int scaledA = Math.min(255, Math.max(a, 52));
                return (scaledA << 24) | borderOuter;
            }
            // Soften harsh dark overlay dividers inside panels.
            if (v <= 36 && a < 180) {
                return (Math.min(a, 72) << 24) | borderOuter;
            }
            return argb;
        }
        int v = ((rgb >> 16) & 255);
        if (v >= 190 && a < 160) {
            return (a << 24) | borderSoft;
        }
        return argb;
    }

    /** Whether bright text (#FFFFFF) or dark ink (#1A2233) has higher contrast on a colored fill. */
    public static boolean needsDarkTextOn(int fillRgb) {
        return luminance(fillRgb) > 0.36;
    }
}
