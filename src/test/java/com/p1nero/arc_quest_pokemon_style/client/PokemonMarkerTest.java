package com.p1nero.arc_quest_pokemon_style.client;

import org.arcadia.arc_quest.client.hud.questmarker.MarkerHudRenderer.DistanceTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class PokemonMarkerTest {
    @Test
    void distinguishesClosestAndFarDespiteSharedTier() {
        assertEquals(DistanceTier.getTierForDistance(2).getTargetValue(),
                DistanceTier.getTierForDistance(64).getTargetValue());
        assertEquals(0f, PokemonHudStyle.markerTier(2));
        assertEquals(0f, PokemonHudStyle.markerTier(3));
        assertEquals(1f, PokemonHudStyle.markerTier(26.5));
        assertEquals(2f, PokemonHudStyle.markerTier(50));
        assertEquals(2f, PokemonHudStyle.markerTier(64));
    }

    @Test
    void opensContinuouslyAcrossDistanceThresholds() {
        float previous = 0f;
        for (int step = 0; step <= 600; step++) {
            float tier = PokemonHudStyle.markerTier(step / 10.0);
            assertTrue(tier >= previous && tier - previous < 0.007f);
            previous = tier;
        }
    }
}
