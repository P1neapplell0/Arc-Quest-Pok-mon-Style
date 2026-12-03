package com.p1nero.arc_quest_pokemon_style.client;

import com.p1nero.arc_quest_pokemon_style.ArcQuestPokemonStyleMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.arcadia.arc_quest.client.hud.dialogue.DialogueScreen;
import org.arcadia.arc_quest.client.hud.guide.GuidePopupOverlay;
import org.arcadia.arc_quest.client.hud.guide.GuideScreen;
import org.arcadia.arc_quest.client.hud.quest.journal.QuestJournalScreen;
import org.arcadia.arc_quest.client.hud.style.api.HudStyleRegistry;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

@EventBusSubscriber(modid = ArcQuestPokemonStyleMod.MOD_ID, value = Dist.CLIENT)
public final class PokemonStyleDemoClient {
    private static final String[] SHOTS = {"dialogue-day", "dialogue-night", "journal-day", "journal-night"};
    private static boolean worldOpened;
    private static int shot;
    private static int ticks;
    private static boolean screenRequested;
    private static boolean captured;

    private PokemonStyleDemoClient() {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!PokemonStyleVillageDemo.enabled()) return;
        Minecraft client = Minecraft.getInstance();
        if (!worldOpened && client.getOverlay() == null) {
            if (client.screen instanceof AccessibilityOnboardingScreen) {
                client.options.onboardAccessibility = false;
                client.setScreen(new TitleScreen());
            } else if (client.screen instanceof TitleScreen title) {
                worldOpened = true;
                client.options.pauseOnLostFocus = false;
                if (!ArcQuestPokemonStyleMod.isPokemonStyle(HudStyleRegistry.activeStyleId())) {
                    HudStyleRegistry.setActiveStyle(ArcQuestPokemonStyleMod.POKEMON_DAY_ID);
                }
                var flows = client.createWorldOpenFlows();
                String world = PokemonStyleVillageDemo.WORLD;
                if (client.getLevelSource().levelExists(world)) {
                    flows.openWorld(world, () -> client.setScreen(title));
                } else {
                    flows.createFreshLevel(world,
                            new LevelSettings(world, GameType.SURVIVAL, false, Difficulty.PEACEFUL, true,
                                    new GameRules(), WorldDataConfiguration.DEFAULT),
                            new WorldOptions(42L, false, false),
                            registry -> registry.registryOrThrow(Registries.WORLD_PRESET)
                                    .getOrThrow(WorldPresets.FLAT).createWorldDimensions(), title);
                }
            }
        }
        if (!Boolean.getBoolean("arc_quest_pokemon_style.capture") || shot >= SHOTS.length
                || client.player == null || client.level == null || client.gameMode == null) return;
        if (GuidePopupOverlay.INSTANCE.isActive()) {
            GuidePopupOverlay.INSTANCE.close();
            return;
        }
        if (client.screen instanceof GuideScreen guide) {
            guide.onClose();
            return;
        }
        if (!screenRequested && client.screen == null) {
            if (++ticks < 50) return;
            HudStyleRegistry.setActiveStyle(shot % 2 == 0
                    ? ArcQuestPokemonStyleMod.POKEMON_DAY_ID : ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID);
            if (shot < 2) {
                var villagers = client.level.getEntitiesOfClass(Villager.class, client.player.getBoundingBox().inflate(4),
                        villager -> PokemonStyleVillageDemo.NPC_NAME.equals(villager.getName().getString()));
                if (villagers.isEmpty()) return;
                client.gameMode.interact(client.player, villagers.getFirst(), InteractionHand.MAIN_HAND);
            } else {
                QuestJournalScreen journal = new QuestJournalScreen();
                client.setScreen(journal);
                var entries = journal.getCurrentEntries();
                for (int index = 0; index < entries.size(); index++) {
                    if (PokemonStyleVillageDemo.SUPPLIES.equals(entries.get(index).questId())) {
                        journal.onEntrySelected(index);
                        break;
                    }
                }
            }
            screenRequested = true;
            ticks = 0;
        } else if (screenRequested && matchesScreen(client.screen)) {
            if (++ticks == 8 && client.screen instanceof DialogueScreen dialogue) {
                dialogue.keyPressed(GLFW.GLFW_KEY_SPACE, 0, 0);
            }
            if (!captured) return;
            if (client.screen instanceof DialogueScreen dialogue) {
                if (!dialogue.keyPressed(GLFW.GLFW_KEY_1 + shot, 0, 0)) return;
            } else {
                client.setScreen(null);
            }
            shot++;
            ticks = 0;
            screenRequested = false;
            captured = false;
        }
    }

    private static boolean matchesScreen(Screen screen) {
        return shot < 2 ? screen instanceof DialogueScreen : screen instanceof QuestJournalScreen;
    }

    @SubscribeEvent
    public static void capture(ScreenEvent.Render.Post event) {
        if (!screenRequested || captured || ticks < 35 || !matchesScreen(event.getScreen())) return;
        Minecraft client = Minecraft.getInstance();
        Path directory = client.gameDirectory.toPath().resolve("screenshots");
        event.getGuiGraphics().flush();
        try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            Files.createDirectories(directory);
            image.writeToFile(directory.resolve(SHOTS[shot] + ".png"));
            captured = true;
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
