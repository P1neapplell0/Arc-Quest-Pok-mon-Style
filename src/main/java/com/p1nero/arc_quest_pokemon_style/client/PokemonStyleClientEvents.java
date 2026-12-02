package com.p1nero.arc_quest_pokemon_style.client;

import com.p1nero.arc_quest_pokemon_style.ArcQuestPokemonStyleMod;
import com.p1nero.arc_quest_pokemon_style.config.PokemonStyleConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.arcadia.arc_quest.client.hud.style.api.HudStyleRegistry;
import org.arcadia.arc_quest.client.hud.style.api.RegisterHudStylesEvent;

import java.io.IOException;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;

@EventBusSubscriber(modid = ArcQuestPokemonStyleMod.MOD_ID, value = Dist.CLIENT)
public final class PokemonStyleClientEvents {
    public static final Predicate<ResourceLocation> HIDE_OTHER_STYLES_FILTER =
            id -> !PokemonStyleConfig.hideOtherStyles() || ArcQuestPokemonStyleMod.isPokemonStyle(id);

    private PokemonStyleClientEvents() {
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        PokemonShaders.register(event);
    }

    @SubscribeEvent
    public static void onRegisterHudStyles(RegisterHudStylesEvent event) {
        event.register(new PokemonHudStyle(ArcQuestPokemonStyleMod.POKEMON_DAY_ID, PokemonPalette.DAY));
        event.register(new PokemonHudStyle(ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID, PokemonPalette.NIGHT));
        HudStyleRegistry.registerStyleFilter(HIDE_OTHER_STYLES_FILTER);
    }
}
