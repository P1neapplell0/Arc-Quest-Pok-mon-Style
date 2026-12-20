package com.p1nero.arc_quest_pokemon_style.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.p1nero.arc_quest_pokemon_style.client.PokemonHudStyle;
import org.arcadia.arc_quest.client.hud.questmarker.MarkerHudRenderer;
import org.arcadia.arc_quest.client.hud.style.HudDraw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = MarkerHudRenderer.class, remap = false)
abstract class MarkerHudRendererMixin {
    @ModifyArg(method = "renderOnScreenMarker", index = 6, require = 0,
            at = @At(value = "INVOKE", target = "Lorg/arcadia/arc_quest/client/hud/questmarker/MarkerRhombusRenderer;draw(Lnet/minecraft/client/gui/GuiGraphics;IFFFFF)V"))
    private float pokemonStyle$markerTier(float tier, @Local(argsOnly = true) double distance) {
        return HudDraw.customStyle() instanceof PokemonHudStyle ? PokemonHudStyle.markerTier(distance) : tier;
    }
}
