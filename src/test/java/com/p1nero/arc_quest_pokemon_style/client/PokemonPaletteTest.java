package com.p1nero.arc_quest_pokemon_style.client;

import org.arcadia.arc_quest.client.hud.style.api.HudSurfaceTone;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class PokemonPaletteTest {
    @Test
    void dayPanelMapsLightTextToHighContrastDarkInk() {
        int mappedWhite = PokemonPalette.DAY.adaptTextInk(0xFFFFFFFF, HudSurfaceTone.PANEL);
        assertEquals(0xFF000000 | PokemonPalette.DAY.textMain(), mappedWhite);
        assertTrue(PokemonPalette.luminance(mappedWhite & 0xFFFFFF) < 0.05);

        int mappedYellow = PokemonPalette.DAY.adaptTextInk(0xFFFFD166, HudSurfaceTone.PANEL);
        assertTrue(PokemonPalette.isChromatic(mappedYellow & 0xFFFFFF));
        assertTrue(PokemonPalette.luminance(mappedYellow & 0xFFFFFF) <= 0.18);
    }

    @Test
    void dayDarkBackdropPreservesLightText() {
        assertEquals(0xFFFFFFFF, PokemonPalette.DAY.adaptTextInk(0xFFFFFFFF, HudSurfaceTone.DARK));
        assertTrue(PokemonPalette.DAY.adaptTextShadow(true, HudSurfaceTone.DARK));
        assertFalse(PokemonPalette.DAY.adaptTextShadow(true, HudSurfaceTone.PANEL));
    }

    @Test
    void dayDecorationPreservesSolidBlackLetterboxAndDarkensTranslucentWhiteDividers() {
        assertEquals(0xFF000000, PokemonPalette.DAY.adaptDecorationInk(0xFF000000));
        int divider = PokemonPalette.DAY.adaptDecorationInk(0x22FFFFFF);
        assertEquals(PokemonPalette.DAY.borderOuter(), divider & 0xFFFFFF);
        assertTrue(((divider >>> 24) & 255) >= 52);
    }

    @Test
    void brightYellowActionNeedsDarkLabel() {
        assertTrue(PokemonPalette.needsDarkTextOn(PokemonPalette.PK_YELLOW));
        assertTrue(PokemonPalette.needsDarkTextOn(0x4FC3F7));
        assertFalse(PokemonPalette.needsDarkTextOn(PokemonPalette.PK_RED));
        assertFalse(PokemonPalette.needsDarkTextOn(PokemonPalette.PK_BLUE));
    }

    @Test
    void darkSurfaceLiftsDimSlateHintsForLegibility() {
        int lifted = PokemonPalette.DAY.adaptTextInk(0xFF667788, HudSurfaceTone.DARK);
        assertTrue(PokemonPalette.luminance(lifted & 0xFFFFFF) >= 0.28);
    }

    @Test
    void nightModeMapsCoolGrayGuideSubtitleAndPlaceholderWithHighContrast() {
        int subtitle = PokemonPalette.NIGHT.adaptTextInk(0xEB89939E, HudSurfaceTone.PANEL);
        assertEquals(PokemonPalette.NIGHT.textMuted(), subtitle & 0xFFFFFF);
        double fgLum = PokemonPalette.luminance(subtitle & 0xFFFFFF);
        double cardLum = PokemonPalette.luminance(PokemonPalette.NIGHT.cardSelected());
        double contrast = (fgLum + 0.05) / (cardLum + 0.05);
        assertTrue(contrast >= 5.0, "Night subtitle contrast too low: " + contrast);

        int placeholder = PokemonPalette.NIGHT.adaptTextInk(0xB489939E, HudSurfaceTone.PANEL);
        assertEquals(PokemonPalette.NIGHT.textMuted(), placeholder & 0xFFFFFF);
        double fieldLum = PokemonPalette.luminance(PokemonPalette.NIGHT.fieldBg());
        double fieldContrast = (fgLum + 0.05) / (fieldLum + 0.05);
        assertTrue(fieldContrast >= 8.0, "Night search placeholder contrast too low: " + fieldContrast);
    }
}
