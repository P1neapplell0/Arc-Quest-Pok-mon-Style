package com.p1nero.arc_quest_pokemon_style;

import com.p1nero.arc_quest_pokemon_style.config.PokemonStyleConfig;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(ArcQuestPokemonStyleMod.MOD_ID)
public final class ArcQuestPokemonStyleMod {
    public static final String MOD_ID = "arc_quest_pokemon_style";
    public static final ResourceLocation POKEMON_DAY_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "pokemon_day");
    public static final ResourceLocation POKEMON_NIGHT_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "pokemon_night");

    public ArcQuestPokemonStyleMod(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, PokemonStyleConfig.SPEC, PokemonStyleConfig.FILE_NAME);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        }
    }

    public static boolean isPokemonStyle(ResourceLocation id) {
        return POKEMON_DAY_ID.equals(id) || POKEMON_NIGHT_ID.equals(id);
    }
}
