package com.p1nero.arc_quest_pokemon_style.client;

import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.arcadia.arc_quest.client.hud.HudAnimUtil;
import org.arcadia.arc_quest.client.hud.style.HudArrowRenderer;
import org.arcadia.arc_quest.client.hud.style.HudStylePalette;
import org.arcadia.arc_quest.client.hud.style.HudStyleRenderer;
import org.arcadia.arc_quest.client.hud.style.api.CustomHudStyle;
import org.arcadia.arc_quest.client.hud.style.api.HudSurfaceTone;

import static com.p1nero.arc_quest_pokemon_style.client.PokemonPalette.*;
import static org.arcadia.arc_quest.client.hud.style.HudStylePalette.*;

/** Mainline Pokémon-inspired Arc Quest UI/HUD style backed by custom GLSL 150 SDF shaders. */
public final class PokemonHudStyle implements CustomHudStyle {
    private final ResourceLocation id;
    private final PokemonPalette palette;

    public PokemonHudStyle(ResourceLocation id, PokemonPalette palette) {
        this.id = id;
        this.palette = palette;
    }

    @Override
    public ResourceLocation id() {
        return id;
    }

    @Override
    public int decorationInk(int argb) {
        return palette.adaptDecorationInk(argb);
    }

    @Override
    public int textInk(int argb, HudSurfaceTone tone) {
        return palette.adaptTextInk(argb, tone);
    }

    @Override
    public int questMarkerTextInk(int argb) {
        return argb;
    }

    @Override
    public boolean textShadow(boolean requestedShadow, HudSurfaceTone tone) {
        return palette.adaptTextShadow(requestedShadow, tone);
    }

    @Override
    public boolean suppressesLegacyChrome() {
        return true;
    }

    @Override
    public int journalChromeTheme(int theme) {
        return screenChromeTheme(theme);
    }

    @Override
    public int screenChromeTheme(int theme) {
        return palette.night() ? PK_BLUE : PK_RED;
    }

    @Override
    public void panel(GuiGraphics g, int x, int y, int w, int h, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return;
        int accent = resolveTheme(theme);
        boolean large = w >= 76 && h >= 52;
        boolean medium = w >= 24 && h >= 18;
        float radius = clampRadius(w, h, large ? 9f : medium ? 6f : 3f);
        float border = clampBorder(w, h, large ? 1.85f : 1.35f);
        float lipY = h >= 26 ? 2.0f : 0f;

        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                0f, 0f,
                radius, border, 0f, 0f,
                large ? 1f : 0f,
                a,
                argb(palette.panelTop(), 1f),
                argb(palette.panelBottom(), 1f),
                argb(palette.borderOuter(), 1f),
                argb(palette.innerHighlightRgb(), palette.panelHighlightAlpha()),
                argb(accent, large ? palette.glowAlpha() : palette.glowAlpha() * 0.7f),
                0,
                argb(palette.shadowRgb(), lipY > 0f ? palette.shadowAlpha() : 0f),
                0f, lipY,
                argb(palette.watermarkRgb(), large ? palette.panelWatermarkAlpha() : 0f)
        ));
    }

    @Override
    public void glassPanel(GuiGraphics g, int x, int y, int w, int h, int background, float alpha, int theme) {
        drawGlassSurface(g, x, y, w, h, background, alpha, theme, 0f);
    }

    @Override
    public void glassAccentPanel(GuiGraphics g, int x, int y, int w, int h, int background, float alpha, int theme) {
        float accentW = (w >= 20 && h >= 14) ? 3.5f : 0f;
        drawGlassSurface(g, x, y, w, h, background, alpha, theme, accentW);
    }

    private void drawGlassSurface(GuiGraphics g, int x, int y, int w, int h,
                                  int background, float alpha, int theme, float accentWidth) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return;
        int accent = resolveTheme(theme);
        boolean large = w >= 88 && h >= 56;
        boolean watermarkEligible = w >= 280 && h >= 160;
        boolean medium = w >= 20 && h >= 16;
        float radius = clampRadius(w, h, large ? 9.5f : medium ? 6f : 2.5f);
        float border = clampBorder(w, h, large ? 1.8f : 1.3f);
        float fillAlpha = palette.glassOpacity();
        float lipY = large ? 2.0f : 0f;

        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                0f, 0f,
                radius, border, 0f, accentWidth,
                watermarkEligible ? 1f : 0f,
                a,
                argb(palette.glassTop(), fillAlpha),
                argb(palette.glassBottom(), fillAlpha),
                argb(palette.borderOuter(), 1f),
                argb(palette.innerHighlightRgb(), palette.panelHighlightAlpha() * 0.85f),
                argb(accent, large ? palette.glowAlpha() : palette.glowAlpha() * 0.6f),
                accentWidth > 0f ? argb(accent, 1f) : 0,
                argb(palette.shadowRgb(), lipY > 0f ? palette.shadowAlpha() : 0f),
                0f, lipY,
                argb(palette.watermarkRgb(), watermarkEligible ? palette.panelWatermarkAlpha() : 0f)
        ));
    }

    @Override
    public void outline(GuiGraphics g, int x, int y, int w, int h, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return;
        int borderRgb = mix(palette.borderOuter(), resolveTheme(theme), 0.32f);
        float radius = clampRadius(w, h, 6f);
        float border = clampBorder(w, h, 1.4f);
        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                0f, 0f,
                radius, border, 0f, 0f, 0f,
                a,
                0, 0,
                argb(borderRgb, 1f),
                0, 0, 0, 0,
                0f, 0f,
                0
        ));
    }

    @Override
    public void card(GuiGraphics g, int x, int y, int w, int h,
                     boolean selected, boolean hovered, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return;
        int accent = resolveTheme(theme);
        // Tiny bullet/diamond slots (e.g. 7x7 marker bullets or 1x1 probes)
        if (w < 12 || h < 12) {
            int fill = selected ? accent : hovered ? mix(palette.cardHover(), accent, 0.35f) : palette.cardBg();
            float r = clampRadius(w, h, Math.min(w, h) * 0.4f);
            float bw = clampBorder(w, h, 1.1f);
            PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                    0f, 0f, r, bw, 0f, 0f, 0f, a,
                    argb(fill, 1f), argb(shade(fill, 0.90f), 1f),
                    argb(palette.borderOuter(), 1f),
                    0, 0, 0, 0, 0f, 0f, 0
            ));
            return;
        }

        int fillTop;
        int fillBottom;
        int borderRgb;
        float borderW;
        float accentW = 0f;
        float lipY = h >= 18 ? 1.5f : 0f;

        if (selected) {
            fillTop = mix(palette.cardSelected(), accent, palette.night() ? 0.18f : 0.11f);
            fillBottom = mix(palette.cardSelected(), accent, palette.night() ? 0.09f : 0.05f);
            borderRgb = palette.night() ? mix(accent, 0xFFFFFF, 0.22f) : palette.borderOuter();
            borderW = 1.75f;
            accentW = w >= 28 ? 4.0f : 2.2f;
            lipY = h >= 18 ? 2.0f : 0f;
        } else if (hovered) {
            fillTop = mix(palette.cardHover(), accent, 0.08f);
            fillBottom = palette.cardHover();
            borderRgb = accent;
            borderW = 1.45f;
        } else {
            fillTop = palette.cardBg();
            fillBottom = palette.night() ? shade(palette.cardBg(), 0.94f) : mix(palette.cardBg(), palette.panelBottom(), 0.55f);
            borderRgb = palette.borderSoft();
            borderW = 1.25f;
        }

        float radius = clampRadius(w, h, 6.5f);
        borderW = clampBorder(w, h, borderW);

        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                0f, 0f,
                radius, borderW, 0f, accentW, 0f,
                a,
                argb(fillTop, 1f),
                argb(fillBottom, 1f),
                argb(borderRgb, 1f),
                argb(palette.innerHighlightRgb(), palette.night() ? 0.10f : 0.55f),
                selected || hovered ? argb(accent, palette.night() ? 0.14f : 0.08f) : 0,
                accentW > 0f ? argb(accent, 1f) : 0,
                argb(palette.shadowRgb(), lipY > 0f ? (selected ? palette.shadowAlpha() : palette.shadowAlpha() * 0.55f) : 0f),
                0f, lipY,
                0
        ));
    }

    @Override
    public void field(GuiGraphics g, int x, int y, int w, int h, boolean focused, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return;
        int accent = resolveTheme(theme);
        int bg = focused ? palette.fieldFocus() : palette.fieldBg();
        int borderRgb = focused ? accent : palette.borderSoft();
        float radius = clampRadius(w, h, Math.min(h * 0.5f, 10f));
        float borderW = clampBorder(w, h, focused ? 1.6f : 1.25f);

        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                0f, 0f,
                radius, borderW, 0f, 0f, 0f,
                a,
                argb(bg, 1f),
                argb(focused ? bg : mix(bg, palette.panelBottom(), 0.35f), 1f),
                argb(borderRgb, 1f),
                0,
                focused ? argb(accent, palette.night() ? 0.14f : 0.09f) : 0,
                0,
                0,
                0f, 0f,
                0
        ));
    }

    @Override
    public int button(GuiGraphics g, int x, int y, int w, int h, HudStyleRenderer.Action action,
                      boolean hovered, boolean enabled, boolean pressed, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return 0;
        int pressOffset = (enabled && pressed && h >= 10) ? 1 : 0;
        int drawY = y + pressOffset;
        int drawH = h - pressOffset;
        float lipY = (enabled && !pressed && drawH >= 14) ? 2.0f : 0f;
        int accent = resolveTheme(theme);

        int fillTop;
        int fillBottom;
        int borderRgb = palette.borderOuter();
        int shadowRgb = palette.borderOuter();
        float shadowA = enabled ? (palette.night() ? 0.65f : 0.85f) : 0f;
        float hiAlpha = 0.32f;
        float effectiveAlpha = enabled ? a : a * 0.55f;

        if (!enabled) {
            fillTop = palette.night() ? 0x263144 : 0xDCE3EE;
            fillBottom = palette.night() ? 0x1D2636 : 0xCBD5E1;
            borderRgb = palette.borderSoft();
            hiAlpha = 0.10f;
        } else if (action == HudStyleRenderer.Action.DANGER) {
            fillTop = hovered ? mix(PK_DANGER_LIGHT, 0xFFFFFF, 0.12f) : PK_DANGER_LIGHT;
            fillBottom = hovered ? mix(PK_DANGER_DARK, 0xFFFFFF, 0.08f) : PK_DANGER_DARK;
        } else if (action == HudStyleRenderer.Action.PRIMARY) {
            int top = mix(accent, 0xFFFFFF, hovered ? 0.24f : 0.12f);
            int bot = shade(accent, hovered ? 0.90f : 0.80f);
            fillTop = top;
            fillBottom = bot;
            hiAlpha = 0.38f;
        } else {
            fillTop = hovered ? palette.btnSecHoverTop() : palette.btnSecTop();
            fillBottom = hovered ? palette.btnSecHoverBottom() : palette.btnSecBottom();
            borderRgb = hovered ? accent : palette.borderOuter();
            shadowRgb = palette.btnSecShadow();
            shadowA = palette.night() ? 0.72f : 0.90f;
            hiAlpha = palette.night() ? 0.14f : 0.50f;
        }

        float radius = clampRadius(w, drawH, Math.min(drawH * 0.5f, 11f));
        float borderW = clampBorder(w, drawH, drawH >= 14 ? 1.55f : 1.15f);

        PokemonShaders.drawRoundedBox(g, x, drawY, w, drawH, new PokemonShaders.BoxSpec(
                0f, 0f,
                radius, borderW, 0f, 0f, 0f,
                effectiveAlpha,
                argb(fillTop, 1f),
                argb(fillBottom, 1f),
                argb(borderRgb, 1f),
                argb(0xFFFFFF, hiAlpha),
                0, 0,
                argb(shadowRgb, lipY > 0f ? shadowA : 0f),
                0f, lipY,
                0
        ));
        return pressOffset;
    }

    @Override
    public int buttonTextColor(HudStyleRenderer.Action action, boolean enabled, float alpha, int theme) {
        float a = unit(alpha);
        if (!enabled) {
            return argb(palette.textMuted(), a * 0.85f);
        }
        if (action == HudStyleRenderer.Action.SECONDARY) {
            return argb(palette.btnSecText(), a);
        }
        if (action == HudStyleRenderer.Action.PRIMARY) {
            int accent = resolveTheme(theme);
            return argb(needsDarkTextOn(accent) ? 0x1A2233 : 0xFFFFFF, a);
        }
        return argb(0xFFFFFF, a);
    }

    @Override
    public boolean buttonTextShadow(HudStyleRenderer.Action action, boolean enabled) {
        if (!enabled || action == HudStyleRenderer.Action.SECONDARY) return false;
        return true;
    }

    @Override
    public boolean buttonTextShadow(HudStyleRenderer.Action action, boolean enabled, int theme) {
        if (!enabled || action == HudStyleRenderer.Action.SECONDARY) return false;
        if (action == HudStyleRenderer.Action.PRIMARY) {
            return !needsDarkTextOn(resolveTheme(theme));
        }
        return true;
    }

    @Override
    public void progress(GuiGraphics g, int x, int y, int w, int h, float fraction, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return;
        int fillTop;
        int fillBottom;
        if (isChromatic(theme)) {
            fillTop = mix(theme & 0xFFFFFF, 0xFFFFFF, 0.34f);
            fillBottom = shade(theme & 0xFFFFFF, 0.82f);
        } else {
            fillTop = PK_GREEN_LIGHT;
            fillBottom = PK_GREEN_DARK;
        }
        PokemonShaders.drawProgress(g, x, y, w, h, fraction,
                argb(HP_TRACK, 1f),
                argb(palette.borderOuter(), 1f),
                fillTop, fillBottom, a);
    }

    @Override
    public void marker(GuiGraphics g, int accent, float tier, boolean pointer) {
        float a = ((accent >>> 24) & 255) / 255f;
        if (a <= 0.003f) return;
        int rgb = accent & 0xFFFFFF;
        if (pointer) {
            float r = 7.5f;
            PokemonShaders.drawPokeBall(g, -r, -r, r * 2f, r * 2f,
                    5, isChromatic(rgb) ? rgb : PK_RED, palette.borderOuter(), a);
            return;
        }
        float clampedTier = Float.isFinite(tier) ? Math.max(0f, Math.min(2f, tier)) : 0f;
        float radius = 11.5f - clampedTier * 2.2f;
        int variant;
        if (clampedTier >= 1.5f) {
            variant = 2; // Ultra Ball
        } else if (clampedTier >= 0.5f) {
            variant = 1; // Great Ball
        } else {
            variant = isChromatic(rgb) ? 4 : 0; // Theme-tinted or Classic Poké Ball
        }
        PokemonShaders.drawPokeBall(g, -radius, -radius, radius * 2f, radius * 2f,
                variant, isChromatic(rgb) ? rgb : PK_RED, palette.borderOuter(), a);
    }

    @Override
    public boolean scrollbar(GuiGraphics g, int x, int y, int w, int h,
                             int thumbY, int thumbHeight, boolean dragging, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return true;
        int accent = resolveTheme(theme);
        float trackR = Math.min(w * 0.5f, 4f);
        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                0f, 0f, trackR, 0f, 0f, 0f, 0f, a,
                argb(palette.scrollTrack(), 0.92f),
                argb(palette.scrollTrack(), 0.92f),
                0, 0, 0, 0, 0, 0f, 0f, 0
        ));
        int ty = Math.max(y, Math.min(y + h - 2, thumbY));
        int th = Math.max(4, Math.min(y + h - ty, thumbHeight));
        float inset = w >= 5 ? 1f : 0f;
        float tw = Math.max(2f, w - inset * 2f);
        int thumbTop = dragging ? mix(accent, 0xFFFFFF, 0.25f) : mix(accent, 0xFFFFFF, 0.08f);
        int thumbBot = dragging ? accent : shade(accent, 0.85f);
        PokemonShaders.drawRoundedBox(g, x + inset, ty, tw, th, new PokemonShaders.BoxSpec(
                0f, 0f, tw * 0.5f, 0f, 0f, 0f, 0f, a,
                argb(thumbTop, 1f),
                argb(thumbBot, 1f),
                0, 0, 0, 0, 0, 0f, 0f, 0
        ));
        return true;
    }

    @Override
    public boolean tabFace(GuiGraphics g, int x, int y, int w, int h,
                           boolean active, boolean hovered, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return true;
        int accent = resolveTheme(theme);
        int fillTop;
        int fillBottom;
        int borderRgb;
        float hiAlpha;
        if (active) {
            fillTop = mix(accent, 0xFFFFFF, 0.14f);
            fillBottom = shade(accent, 0.84f);
            borderRgb = palette.borderOuter();
            hiAlpha = 0.36f;
        } else if (hovered) {
            fillTop = palette.cardHover();
            fillBottom = mix(palette.cardHover(), palette.panelBottom(), 0.45f);
            borderRgb = accent;
            hiAlpha = palette.night() ? 0.14f : 0.45f;
        } else {
            fillTop = palette.cardBg();
            fillBottom = palette.night() ? shade(palette.cardBg(), 0.92f) : palette.panelBottom();
            borderRgb = palette.borderOuter();
            hiAlpha = palette.night() ? 0.08f : 0.35f;
        }
        float radius = clampRadius(w, h, 5.5f);
        float borderW = clampBorder(w, h, 1.55f);
        float lipY = h >= 14 ? 2.0f : 0f;
        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                0f, 0f,
                radius, borderW, -0.176f, 0f, 0f,
                a,
                argb(fillTop, 1f),
                argb(fillBottom, 1f),
                argb(borderRgb, 1f),
                argb(0xFFFFFF, hiAlpha),
                0, 0,
                argb(palette.borderOuter(), lipY > 0f ? (active ? 0.85f : 0.45f) : 0f),
                0f, lipY,
                0
        ));
        return true;
    }

    @Override
    public int tabTextColor(boolean active, boolean hovered, int alpha, int theme) {
        int a = Math.max(0, Math.min(255, alpha));
        if (active) {
            int accent = resolveTheme(theme);
            return HudAnimUtil.withAlpha(needsDarkTextOn(accent) ? 0x1A2233 : 0xFFFFFF, a);
        }
        return HudAnimUtil.withAlpha(hovered ? palette.textMain() : palette.textSub(), a);
    }

    @Override
    public boolean tabTextShadow(boolean active, boolean hovered) {
        return active || palette.night();
    }

    @Override
    public boolean tabTextShadow(boolean active, boolean hovered, int theme) {
        if (active) {
            return !needsDarkTextOn(resolveTheme(theme));
        }
        return palette.night();
    }

    @Override
    public boolean arrow(GuiGraphics g, int x, int y, HudArrowRenderer.Direction direction, int color) {
        float a = ((color >>> 24) & 255) / 255f;
        if (a <= 0.003f) return true;
        float half = 3.6f;
        g.pose().pushPose();
        try {
            g.pose().translate(x, y, 0f);
            if (direction == HudArrowRenderer.Direction.DOWN) {
                g.pose().mulPose(Axis.ZP.rotationDegrees(90f));
            } else if (direction == HudArrowRenderer.Direction.LEFT) {
                g.pose().mulPose(Axis.ZP.rotationDegrees(180f));
            }
            PokemonShaders.drawPokeBall(g, -half, -half, half * 2f, half * 2f,
                    7, color & 0xFFFFFF, palette.borderOuter(), a);
        } finally {
            g.pose().popPose();
        }
        return true;
    }

    @Override
    public boolean accentBar(GuiGraphics g, int x, int y, int height, float alpha, int theme) {
        float a = unit(alpha);
        if (height <= 0 || a <= 0.003f) return true;
        int accent = resolveTheme(theme);
        PokemonShaders.drawRoundedBox(g, x, y, 3f, height, new PokemonShaders.BoxSpec(
                0f, 0f, 1.5f, 0f, 0f, 0f, 0f, a,
                argb(mix(accent, 0xFFFFFF, 0.14f), 1f),
                argb(shade(accent, 0.82f), 1f),
                0, 0, 0, 0, 0, 0f, 0f, 0
        ));
        return true;
    }

    @Override
    public boolean dialogueBox(GuiGraphics g, int x, int y, int w, int h, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return true;
        float radius = Math.min(16f, Math.min(w, h) * 0.34f);
        float fillAlpha = palette.night() ? 0.94f : 0.96f;
        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                5f, 7f,
                radius, 2.4f, 0f, 5.0f, 2f,
                a,
                argb(palette.glassTop(), fillAlpha),
                argb(palette.glassBottom(), fillAlpha),
                argb(palette.borderOuter(), 1f),
                argb(palette.innerHighlightRgb(), palette.night() ? 0.16f : 0.72f),
                argb(PK_RED, palette.night() ? 0.10f : 0.055f),
                argb(PK_RED, 1f),
                argb(palette.shadowRgb(), palette.night() ? 0.56f : 0.34f),
                0f, 3.5f,
                argb(palette.watermarkRgb(), palette.dialogueWatermarkAlpha())
        ));
        return true;
    }

    public int dialogueBodyLeftInset() {
        return 30;
    }

    public int dialogueBodyTopInset(boolean hasSpeaker) {
        return hasSpeaker ? 23 : 18;
    }

    @Override
    public boolean dialogueSpeaker(GuiGraphics g, Font font, Component speaker,
                                   int boxX, int boxY, int textBaseX, int speakerY, float alpha, int theme) {
        float a = unit(alpha);
        if (a <= 0.02f) return true;
        int textAlpha = Math.round(255f * a);
        int nameW = font.width(speaker);
        float ballSize = 10.5f;
        int padLeft = 7;
        int gap = 5;
        int padRight = 11;
        int tagW = Math.max(46, Math.round(padLeft + ballSize + gap + nameW + padRight));
        int tagH = 18;
        int tagX = boxX + 16;
        int tagY = boxY - 8;

        PokemonShaders.drawRoundedBox(g, tagX, tagY, tagW, tagH, new PokemonShaders.BoxSpec(
                3f, 4f,
                tagH * 0.5f, 1.8f, 0f, 0f, 0f,
                a,
                argb(0x212B40, 1f),
                argb(SPEAKER_CAPSULE, 1f),
                argb(palette.borderOuter(), 1f),
                argb(0xFFFFFF, 0.22f),
                0, 0,
                argb(0x000000, 0.36f),
                0f, 2.2f,
                0
        ));
        PokemonShaders.drawPokeBall(g, tagX + padLeft, tagY + (tagH - ballSize) * 0.5f,
                ballSize, ballSize, 0, PK_RED, palette.borderOuter(), a);
        g.drawString(font, speaker.getVisualOrderText(),
                Math.round(tagX + padLeft + ballSize + gap),
                tagY + (tagH - font.lineHeight) / 2 + 1,
                HudAnimUtil.withAlpha(0xFFFFFF, textAlpha), true);
        return true;
    }

    @Override
    public boolean dialogueChoice(GuiGraphics g, Font font, FormattedCharSequence text,
                                  int x, int y, int w, int h,
                                  boolean hovered, boolean selected, boolean enabled,
                                  float hoverEase, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.02f) return true;
        float focus = enabled ? Math.max(unit(hoverEase), (hovered || selected) ? 1f : 0f) : 0f;
        float effectiveAlpha = enabled ? a : a * 0.52f;

        int idleTop = palette.night() ? 0x212E46 : 0xFFFFFF;
        int idleBot = palette.night() ? 0x182236 : 0xF1F5FA;
        int hoverTop = 0x222D42;
        int hoverBot = SPEAKER_CAPSULE;

        int fillTop = mix(idleTop, hoverTop, focus);
        int fillBot = mix(idleBot, hoverBot, focus);
        int borderRgb = mix(palette.borderOuter(), PK_YELLOW, focus);
        float radius = clampRadius(w, h, h * 0.5f);
        float lipY = h >= 14 ? 2.0f : 0f;

        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                0f, 0f,
                radius, 1.85f, 0f, focus > 0.1f ? 4.2f * focus : 0f, 0f,
                effectiveAlpha,
                argb(fillTop, 0.97f),
                argb(fillBot, 0.97f),
                argb(borderRgb, 1f),
                argb(0xFFFFFF, palette.night() ? 0.16f : (0.55f + (0.18f - 0.55f) * focus)),
                focus > 0.05f ? argb(PK_YELLOW, 0.09f * focus) : 0,
                argb(PK_RED, focus),
                argb(palette.borderOuter(), lipY > 0f ? 0.55f : 0f),
                0f, lipY,
                0
        ));

        float iconSize = 9.5f;
        float iconX = x + 9f;
        float iconY = y + (h - lipY - iconSize) * 0.5f;
        if (focus > 0.08f) {
            PokemonShaders.drawPokeBall(g, iconX, iconY, iconSize, iconSize,
                    0, PK_RED, palette.borderOuter(), effectiveAlpha * focus);
        }

        int textColorRgb = enabled
                ? mix(palette.textMain(), 0xFFFFFF, focus)
                : palette.textMuted();
        int textAlpha = Math.round(255f * effectiveAlpha);
        int textX = Math.round(x + 14f + focus * 10f);
        int textY = y + (h - Math.round(lipY) - font.lineHeight) / 2 + 1;
        g.drawString(font, text, textX, textY,
                HudAnimUtil.withAlpha(textColorRgb, textAlpha), focus > 0.45f || palette.night());
        return true;
    }

    @Override
    public boolean dialogueContinueIndicator(GuiGraphics g, int x, int y, float timeSec, float alpha) {
        float a = unit(alpha);
        if (a <= 0.02f) return true;
        float bounce = (float) Math.sin(timeSec * 6.0f) * 1.8f;
        float pulse = 0.78f + 0.22f * (float) Math.abs(Math.sin(timeSec * 3.5f));
        PokemonShaders.drawPokeBall(g, x - 4f, y - 1f + bounce, 9.5f, 9.5f,
                6, PK_RED, palette.borderOuter(), a * pulse);
        return true;
    }

    @Override
    public boolean dialogueContinueIndicator(GuiGraphics g, int x, int y, int boxX, int boxY, int boxW, int boxH,
                                             float timeSec, float alpha) {
        float a = unit(alpha);
        if (a <= 0.02f) return true;
        float bounce = (float) Math.sin(timeSec * 6.0f) * 1.8f;
        float pulse = 0.80f + 0.20f * (float) Math.abs(Math.sin(timeSec * 3.5f));
        float anchorX = boxX + boxW - 22f;
        float anchorY = boxY + boxH - 16.5f + bounce;
        PokemonShaders.drawPokeBall(g, anchorX, anchorY, 10f, 10f,
                6, PK_RED, palette.borderOuter(), a * pulse);
        return true;
    }

    @Override
    public boolean toastPanel(GuiGraphics g, int x, int y, int w, int h, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return true;
        int accent = resolveTheme(theme);
        float radius = clampRadius(w, h, 9f);
        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                3f, 4f,
                radius, 1.85f, 0f, 4.5f, 1f,
                a,
                argb(palette.glassTop(), 0.96f),
                argb(palette.glassBottom(), 0.96f),
                argb(palette.borderOuter(), 1f),
                argb(palette.innerHighlightRgb(), palette.panelHighlightAlpha() * 0.85f),
                argb(accent, palette.glowAlpha() * 1.1f),
                argb(accent, 1f),
                argb(palette.shadowRgb(), palette.night() ? 0.52f : 0.30f),
                0f, 2.5f,
                argb(palette.watermarkRgb(), palette.panelWatermarkAlpha() * 0.9f)
        ));
        if (w >= 90 && h >= 22) {
            float ball = Math.min(11.5f, h - 10f);
            PokemonShaders.drawPokeBall(g, x + w - ball - 6.5f, y + (h - ball) * 0.5f,
                    ball, ball, 4, accent, palette.borderOuter(), a * 0.92f);
        }
        return true;
    }

    @Override
    public int toastRightReserve() {
        return 18;
    }

    @Override
    public boolean splashCard(GuiGraphics g, int w, int h, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return true;
        int accent = resolveTheme(theme);
        PokemonShaders.drawRoundedBox(g, 0, 0, w, h, new PokemonShaders.BoxSpec(
                4f, 6f,
                12f, 2.4f, 0f, 6.0f, 1f,
                a,
                argb(palette.panelTop(), 0.97f),
                argb(palette.panelBottom(), 0.97f),
                argb(palette.borderOuter(), 1f),
                argb(palette.innerHighlightRgb(), palette.panelHighlightAlpha()),
                argb(accent, palette.glowAlpha() * 1.35f),
                argb(accent, 1f),
                argb(palette.shadowRgb(), palette.night() ? 0.56f : 0.36f),
                0f, 3.5f,
                argb(palette.watermarkRgb(), palette.panelWatermarkAlpha() * 1.15f)
        ));
        return true;
    }

    @Override
    public boolean configRow(GuiGraphics g, int x, int y, int w, int h, boolean hovered, float alpha, int theme) {
        float a = unit(alpha);
        if (w <= 0 || h <= 0 || a <= 0.003f) return true;
        int accent = resolveTheme(theme);
        int fillTop = hovered ? palette.cardHover() : palette.cardBg();
        int fillBot = hovered
                ? mix(palette.cardHover(), palette.panelBottom(), 0.35f)
                : mix(palette.cardBg(), palette.panelBottom(), 0.45f);
        int borderRgb = hovered ? accent : palette.borderSoft();
        float radius = clampRadius(w, h, 7f);
        float lipY = h >= 20 ? 1.5f : 0f;
        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                0f, 0f,
                radius, hovered ? 1.55f : 1.25f, 0f, 3.2f, 0f,
                a,
                argb(fillTop, 1f),
                argb(fillBot, 1f),
                argb(borderRgb, 1f),
                argb(palette.innerHighlightRgb(), palette.night() ? 0.09f : 0.50f),
                hovered ? argb(accent, palette.night() ? 0.12f : 0.06f) : 0,
                argb(accent, hovered ? 1f : 0.85f),
                argb(palette.shadowRgb(), lipY > 0f ? palette.shadowAlpha() * 0.55f : 0f),
                0f, lipY,
                0
        ));
        return true;
    }

    @Override
    public boolean listRowHover(GuiGraphics g, int x, int y, int w, int h, float hover, float alpha, int theme) {
        float a = unit(alpha) * unit(hover);
        if (w <= 0 || h <= 0 || a <= 0.004f) return true;
        int accent = resolveTheme(theme);
        float radius = clampRadius(w, h, 6f);
        PokemonShaders.drawRoundedBox(g, x, y, w, h, new PokemonShaders.BoxSpec(
                0f, 0f,
                radius, 1.15f, 0f, 0f, 0f,
                a,
                argb(palette.cardHover(), palette.night() ? 0.72f : 0.85f),
                argb(palette.cardHover(), palette.night() ? 0.62f : 0.75f),
                argb(accent, 0.72f),
                0,
                argb(accent, 0.12f),
                0, 0,
                0f, 0f,
                0
        ));
        return true;
    }

    private static float clampRadius(int w, int h, float target) {
        int minDim = Math.min(w, h);
        if (minDim < 5) return 0f;
        return Math.min(target, minDim * 0.45f);
    }

    private static float clampBorder(int w, int h, float target) {
        int minDim = Math.min(w, h);
        if (minDim < 6) return 0f;
        return Math.min(target, minDim * 0.22f);
    }
}
