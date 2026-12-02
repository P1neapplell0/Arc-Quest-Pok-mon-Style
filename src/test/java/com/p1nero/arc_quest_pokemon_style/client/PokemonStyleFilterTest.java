package com.p1nero.arc_quest_pokemon_style.client;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.p1nero.arc_quest_pokemon_style.ArcQuestPokemonStyleMod;
import com.p1nero.arc_quest_pokemon_style.config.PokemonStyleConfig;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.arcadia.arc_quest.client.hud.style.api.HudStyleRegistry;
import org.arcadia.arc_quest.config.ArcQuestConfig;
import org.arcadia.arc_quest.config.HudArtStyle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class PokemonStyleFilterTest {
    @BeforeAll
    static void setUpSpecsAndStyles() throws Exception {
        loadInMemory(ArcQuestConfig.SPEC);
        loadInMemory(PokemonStyleConfig.SPEC);
        if (HudStyleRegistry.get(ArcQuestPokemonStyleMod.POKEMON_DAY_ID) == null) {
            HudStyleRegistry.register(new PokemonHudStyle(ArcQuestPokemonStyleMod.POKEMON_DAY_ID, PokemonPalette.DAY));
        }
        if (HudStyleRegistry.get(ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID) == null) {
            HudStyleRegistry.register(new PokemonHudStyle(ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID, PokemonPalette.NIGHT));
        }
    }

    private static void loadInMemory(ModConfigSpec spec) throws Exception {
        if (spec.isLoaded()) return;
        CommentedConfig config = CommentedConfig.inMemory();
        spec.correct(config);
        Class<?> loadedClass = Class.forName("net.neoforged.fml.config.LoadedConfig");
        Constructor<?> ctor = loadedClass.getDeclaredConstructor(
                CommentedConfig.class, Path.class, ModConfig.class);
        ctor.setAccessible(true);
        IConfigSpec.ILoadedConfig loaded = (IConfigSpec.ILoadedConfig) ctor.newInstance(config, null, null);
        spec.acceptConfig(loaded);
    }

    @AfterEach
    void restoreDefaults() {
        HudStyleRegistry.unregisterStyleFilter(PokemonStyleClientEvents.HIDE_OTHER_STYLES_FILTER);
        PokemonStyleConfig.HIDE_OTHER_STYLES.set(false);
        ArcQuestConfig.HUD_CUSTOM_STYLE.set("");
        ArcQuestConfig.HUD_ART_STYLE.set(HudArtStyle.DEFAULT);
    }

    @Test
    void hideOtherStylesFalseKeepsAllStylesSelectable() {
        HudStyleRegistry.registerStyleFilter(PokemonStyleClientEvents.HIDE_OTHER_STYLES_FILTER);
        PokemonStyleConfig.HIDE_OTHER_STYLES.set(false);

        List<ResourceLocation> selectable = HudStyleRegistry.selectableStyleIds();
        assertTrue(selectable.contains(HudStyleRegistry.builtinId(HudArtStyle.DEFAULT)));
        assertTrue(selectable.contains(ArcQuestPokemonStyleMod.POKEMON_DAY_ID));
        assertTrue(selectable.contains(ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID));
        assertEquals(HudStyleRegistry.allStyleIds(), selectable);
    }

    @Test
    void hideOtherStylesTrueExposesOnlyPokemonDayAndNight() {
        HudStyleRegistry.registerStyleFilter(PokemonStyleClientEvents.HIDE_OTHER_STYLES_FILTER);
        ArcQuestConfig.HUD_CUSTOM_STYLE.set("");
        ArcQuestConfig.HUD_ART_STYLE.set(HudArtStyle.DEFAULT);
        PokemonStyleConfig.HIDE_OTHER_STYLES.set(true);

        List<ResourceLocation> selectable = HudStyleRegistry.selectableStyleIds();
        assertEquals(List.of(
                ArcQuestPokemonStyleMod.POKEMON_DAY_ID,
                ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID
        ), selectable);
        assertEquals(ArcQuestPokemonStyleMod.POKEMON_DAY_ID, HudStyleRegistry.activeStyleId());
        assertNotNull(HudStyleRegistry.activeCustomStyle());

        assertEquals(ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID, HudStyleRegistry.cycleActiveStyle());
        assertEquals(ArcQuestPokemonStyleMod.POKEMON_DAY_ID, HudStyleRegistry.cycleActiveStyle());

        HudStyleRegistry.setActiveStyle(ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID);
        HudStyleRegistry.resetActiveStyle();
        assertEquals(ArcQuestPokemonStyleMod.POKEMON_DAY_ID, HudStyleRegistry.activeStyleId());
    }
}
