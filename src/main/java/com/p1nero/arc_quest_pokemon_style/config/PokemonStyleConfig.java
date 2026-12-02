package com.p1nero.arc_quest_pokemon_style.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PokemonStyleConfig {
    public static final String FILE_NAME = "arc_quest_pokemon_style-client.toml";
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue HIDE_OTHER_STYLES;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("style_visibility");
        HIDE_OTHER_STYLES = builder
                .comment("Hide all non-Pokémon HUD art styles in Arc Quest settings so only Pokémon Day and Pokémon Night can be selected.")
                .translation("arc_quest_pokemon_style.configuration.hide_other_styles")
                .define("hide_other_styles", false);
        builder.pop();
        SPEC = builder.build();
    }

    private PokemonStyleConfig() {
    }

    public static boolean hideOtherStyles() {
        return SPEC.isLoaded() && Boolean.TRUE.equals(HIDE_OTHER_STYLES.get());
    }
}
