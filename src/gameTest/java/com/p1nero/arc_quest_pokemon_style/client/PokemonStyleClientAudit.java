package com.p1nero.arc_quest_pokemon_style.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.p1nero.arc_quest_pokemon_style.ArcQuestPokemonStyleMod;
import com.p1nero.arc_quest_pokemon_style.config.PokemonStyleConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.arcadia.arc_quest.client.config.ArcQuestModConfigScreen;
import org.arcadia.arc_quest.client.config.ArcQuestTextConfigScreen;
import org.arcadia.arc_quest.client.config.ArcQuestTextTarget;
import org.arcadia.arc_quest.client.config.ArcQuestTrackerLayoutScreen;
import org.arcadia.arc_quest.client.hud.dialogue.DialogueScreen;
import org.arcadia.arc_quest.client.hud.gacha.GachaScreen;
import org.arcadia.arc_quest.client.hud.guide.GuideListScreen;
import org.arcadia.arc_quest.client.hud.guide.GuideScreen;
import org.arcadia.arc_quest.client.hud.quest.journal.QuestJournalScreen;
import org.arcadia.arc_quest.client.hud.quest.journal.JournalTypes;
import org.arcadia.arc_quest.client.hud.quest.journal.component.JournalTabStrip;
import org.arcadia.arc_quest.client.hud.quest.toast.QuestNotificationToast;
import org.arcadia.arc_quest.client.hud.quest.toast.QuestToastManager;
import org.arcadia.arc_quest.client.hud.quest.tracker.QuestTrackerPanel;
import org.arcadia.arc_quest.client.hud.quest.tracker.TrackerLayout;
import org.arcadia.arc_quest.client.hud.quest.tracker.TrackerStyle;
import org.arcadia.arc_quest.client.hud.questmarker.MarkerHudRenderer;
import org.arcadia.arc_quest.client.hud.shop.SimpleTradePanel;
import org.arcadia.arc_quest.client.hud.shop.TradeScreen;
import org.arcadia.arc_quest.client.hud.style.HudArrowRenderer;
import org.arcadia.arc_quest.client.hud.style.HudDraw;
import org.arcadia.arc_quest.client.hud.style.HudStyleRenderer;
import org.arcadia.arc_quest.client.hud.style.api.HudStyleRegistry;
import org.arcadia.arc_quest.client.hud.style.api.HudSurfaceTone;
import org.arcadia.arc_quest.client.hud.component.HudRect;
import org.arcadia.arc_quest.config.ArcQuestConfig;
import org.arcadia.arc_quest.guide.network.ClientGuideCache;
import org.arcadia.arc_quest.guide.registry.GuideRegistry;
import org.arcadia.arc_quest.quest.api.QuestDefinition;
import org.arcadia.arc_quest.quest.data.QuestRuntimeData;
import org.arcadia.arc_quest.quest.network.ClientQuestCache;
import org.arcadia.arc_quest.trade.gacha.network.ClientGachaCache;
import org.arcadia.arc_quest.quest.registry.QuestRegistry;
import org.arcadia.arc_quest.trade.network.ClientTradeCache;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Autonomous title-screen visual & framebuffer audit for Arc Quest: Pokémon Style (no world required). */
@EventBusSubscriber(modid = ArcQuestPokemonStyleMod.MOD_ID, value = Dist.CLIENT)
public final class PokemonStyleClientAudit {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String MARKER = "[POKEMON_STYLE_AUDIT]";
    private static final int[] THEMES = {0x2A75BB, 0xE3350D, 0xFFCB05, 0x7C3AED};
    private static final int[] SMALL_WIDTHS = {1, 7, 61, 72};
    private static final int[] SMALL_HEIGHTS = {1, 7, 13, 18};

    private record Case(String name, ResourceLocation styleId, int scale, Supplier<Screen> screen, boolean hoverChoice) {
        Case(String name, ResourceLocation styleId, int scale, Supplier<Screen> screen) {
            this(name, styleId, scale, screen, false);
        }
    }

    private static final List<Case> CASES = new ArrayList<>();
    private static final Map<Path, byte[]> SAVED_FILES = new LinkedHashMap<>();

    private static boolean finished;
    private static boolean capturedBaseline;
    private static boolean captured;
    private static long startedNanos;
    private static long openedNanos;
    private static int step;
    private static int frames;
    private static int caseIndex = -1;
    private static int screenshots;
    private static int oldScale;
    private static boolean oldPause;
    private static double oldVolume;
    private static ResourceLocation originalStyleId;
    private static Screen oldScreen;
    private static Screen expected;
    private static Map<String, QuestRuntimeData> oldActive;
    private static Map<ResourceLocation, QuestDefinition> oldDefinitions;

    private PokemonStyleClientAudit() {
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("arc_quest_pokemon_style.audit") || finished) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            if (startedNanos == 0) {
                startedNanos = System.nanoTime();
                LOG.info("{} START noWorld=true", MARKER);
            }
            check(System.nanoTime() - startedNanos < 240_000_000_000L, "Timed out at step " + step + " case " + caseIndex);
            check(mc.level == null && mc.player == null && mc.getSingleplayerServer() == null, "A world was unexpectedly opened");

            if (step == 0) {
                if (mc.getOverlay() != null) return;
                if (mc.screen instanceof AccessibilityOnboardingScreen) {
                    mc.options.onboardAccessibility = false;
                    mc.setScreen(new TitleScreen());
                    return;
                }
                if (!(mc.screen instanceof TitleScreen)) return;
                setupBaseline(mc);
                verifyRegistryAndShaders();
                buildCases();
                step = 1;
                caseIndex = 0;
                showCase();
                return;
            }
            if (frames < 22 || System.nanoTime() - openedNanos < 700_000_000L || !captured) return;
            if (++caseIndex >= CASES.size()) {
                finish(null);
            } else {
                showCase();
            }
        } catch (Throwable error) {
            finish(error);
        }
    }

    private static void verifyRegistryAndShaders() throws Exception {
        check(PokemonShaders.isReady(), "Pokémon GLSL 150 shaders did not register cleanly");
        var dayStyle = HudStyleRegistry.get(ArcQuestPokemonStyleMod.POKEMON_DAY_ID);
        check(dayStyle != null, "pokemon_day style missing from registry");
        check(!dayStyle.buttonTextShadow(HudStyleRenderer.Action.PRIMARY, true, PokemonPalette.PK_YELLOW), "Bright yellow button must not use dark text shadow");
        check(!dayStyle.tabTextShadow(true, false, PokemonPalette.PK_YELLOW), "Bright yellow active tab must not use dark text shadow");
        check(dayStyle.toastRightReserve() >= 16, "Toast right reserve must protect Poké Ball badge");
        check(HudStyleRegistry.get(ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID) != null, "pokemon_night style missing from registry");

        HudStyleRegistry.setActiveStyle(ArcQuestPokemonStyleMod.POKEMON_DAY_ID);
        ArcQuestConfig.SPEC.save();
        check(ArcQuestPokemonStyleMod.POKEMON_DAY_ID.equals(HudStyleRegistry.activeStyleId()), "pokemon_day did not activate");
        String configText = Files.readString(FMLPaths.CONFIGDIR.get().resolve("arc_quest-client.toml"));
        check(configText.contains("arc_quest_pokemon_style:pokemon_day"), "pokemon_day was not persisted to arc_quest-client.toml");

        HudStyleRegistry.setActiveStyle(ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID);
        check(ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID.equals(HudStyleRegistry.activeStyleId()), "pokemon_night did not activate");
        HudStyleRegistry.resetActiveStyle();
        check(!HudDraw.isCustomStyled(), "resetActiveStyle did not clear custom style");

        boolean prevHide = PokemonStyleConfig.HIDE_OTHER_STYLES.get();
        try {
            PokemonStyleConfig.HIDE_OTHER_STYLES.set(false);
            check(HudStyleRegistry.selectableStyleIds().size() > 2,
                    "Expected built-in styles when hide_other_styles=false");
            PokemonStyleConfig.HIDE_OTHER_STYLES.set(true);
            List<ResourceLocation> restricted = HudStyleRegistry.selectableStyleIds();
            check(restricted.equals(List.of(ArcQuestPokemonStyleMod.POKEMON_DAY_ID, ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID)),
                    "Expected only pokemon_day and pokemon_night when hide_other_styles=true, got " + restricted);
            HudStyleRegistry.resetActiveStyle();
            check(ArcQuestPokemonStyleMod.POKEMON_DAY_ID.equals(HudStyleRegistry.activeStyleId()),
                    "Reset under hide_other_styles=true did not select pokemon_day");
            check(ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID.equals(HudStyleRegistry.cycleActiveStyle()),
                    "Cycle 1 under hide_other_styles=true did not select pokemon_night");
            check(ArcQuestPokemonStyleMod.POKEMON_DAY_ID.equals(HudStyleRegistry.cycleActiveStyle()),
                    "Cycle 2 under hide_other_styles=true did not wrap to pokemon_day");
        } finally {
            PokemonStyleConfig.HIDE_OTHER_STYLES.set(prevHide);
            HudStyleRegistry.resetActiveStyle();
        }
    }

    @SuppressWarnings("unchecked")
    private static void setupBaseline(Minecraft mc) throws Exception {
        oldScreen = mc.screen;
        oldScale = mc.options.guiScale().get();
        oldPause = mc.options.pauseOnLostFocus;
        oldVolume = mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).get();
        originalStyleId = HudStyleRegistry.activeStyleId();

        Path cfg = FMLPaths.CONFIGDIR.get().resolve("arc_quest-client.toml");
        SAVED_FILES.put(cfg, Files.exists(cfg) ? Files.readAllBytes(cfg) : null);
        Path options = mc.gameDirectory.toPath().resolve("options.txt");
        SAVED_FILES.put(options, Files.exists(options) ? Files.readAllBytes(options) : null);

        oldActive = new LinkedHashMap<>(activeQuests());
        oldDefinitions = (Map<ResourceLocation, QuestDefinition>) field(QuestRegistry.class, "clientPresentationRegistry");
        capturedBaseline = true;

        mc.options.pauseOnLostFocus = false;
        mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0d);

        var q1 = QuestRegistry.getServerDefinition(ResourceLocation.parse(PokemonStyleAuditFixtures.QUEST_ID));
        var q2 = QuestRegistry.getServerDefinition(ResourceLocation.parse(PokemonStyleAuditFixtures.QUEST_ID_2));
        check(q1 != null && q2 != null, "Audit quest fixtures were not registered");

        var r1 = new QuestRuntimeData(PokemonStyleAuditFixtures.QUEST_ID, "starter", 3, 0, 1781000000000L, 0);
        r1.setObjectiveProgress("starter", 0, 6);
        r1.setObjectiveProgress("starter", 1, 1);
        activeQuests().put(PokemonStyleAuditFixtures.QUEST_ID, r1);

        var r2 = new QuestRuntimeData(PokemonStyleAuditFixtures.QUEST_ID_2, "battle", 1, 0, 1781000000000L, 0);
        r2.setObjectiveProgress("battle", 0, 4);
        activeQuests().put(PokemonStyleAuditFixtures.QUEST_ID_2, r2);

        QuestRegistry.replaceClientPresentationSnapshot(Map.of(q1.getId(), q1, q2.getId(), q2));
        ClientGuideCache.INSTANCE.applySync(
                List.of(ResourceLocation.parse(PokemonStyleAuditFixtures.GUIDE_ID)),
                List.of(ResourceLocation.parse(PokemonStyleAuditFixtures.GUIDE_ID))
        );
        boolean[] visible = {true, true, true, true, true};
        boolean[] canBuy = {true, true, false, true, true};
        int[] maximums = {-1, -1, -1, -1, -1};
        ClientTradeCache.INSTANCE.updateSession(
                PokemonStyleAuditFixtures.SHOP_ID,
                new int[5], maximums, new long[5], new long[5], new long[5],
                new int[5], new long[5], new int[5], visible, canBuy
        );
        long nowMs = System.currentTimeMillis();
        ClientGachaCache.INSTANCE.updateSessionWithHistory(
                PokemonStyleAuditFixtures.GACHA_ID,
                6, 14, true, 10,
                nowMs - 60_000L, 0L, 0L,
                0, 0L, 0,
                List.of(
                        new ClientGachaCache.DrawRecord("capsule_2", "RARE", 1, false, nowMs - 30_000L),
                        new ClientGachaCache.DrawRecord("capsule_4", "LEGENDARY", 1, true, nowMs - 10_000L)
                )
        );
        GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), 1270, 710);
    }

    private static void buildCases() {
        ResourceLocation[] styles = {
                ArcQuestPokemonStyleMod.POKEMON_DAY_ID,
                ArcQuestPokemonStyleMod.POKEMON_NIGHT_ID
        };
        for (ResourceLocation style : styles) {
            CASES.add(new Case("controls", style, 2, ControlsShowcaseProbe::new));
            CASES.add(new Case("geometry", style, 2, GeometryProbe::new));
            CASES.add(new Case("geometry", style, 3, GeometryProbe::new));
            CASES.add(new Case("dialogue", style, 2, () -> new DialogueScreen(
                    PokemonStyleAuditFixtures.QUEST_ID,
                    Component.literal("大木博士 · Prof. Oak"),
                    Component.literal("欢迎来到宝可梦的世界！这枚精灵球里装着你的最初伙伴。\n准备好开启前往真新镇与常磐道馆的全新冒险了吗？"),
                    new Component[]{
                            Component.literal("领取精灵球与图鉴 / Receive Poké Ball"),
                            Component.literal("询问附近的道馆情报 / Ask about Gyms"),
                            Component.literal("稍后再来拜访 / Maybe later")
                    },
                    false, false, 0
            ), true));
            CASES.add(new Case("dialogue-continue", style, 2, () -> new DialogueScreen(
                    PokemonStyleAuditFixtures.QUEST_ID,
                    Component.literal("冠军 竹兰 · Cynthia"),
                    Component.literal("当你与伙伴们心意相通之时，全新的道路便会在前方展开。\n点击屏幕继续这段传说之旅吧！"),
                    new Component[0],
                    false, false, 0
            )));
            CASES.add(new Case("journal", style, 2, QuestJournalScreen::new));
            CASES.add(new Case("journal", style, 3, QuestJournalScreen::new));
            CASES.add(new Case("journal-completed", style, 2, QuestJournalScreen::new));
            CASES.add(new Case("journal-failed", style, 2, QuestJournalScreen::new));
            CASES.add(new Case("tracker-toast", style, 2, HudOverlayProbe::new));
            CASES.add(new Case("shop", style, 2, () -> new TradeScreen(PokemonStyleAuditFixtures.SHOP_ID)));
            CASES.add(new Case("quick-shop", style, 2, () -> new SimpleTradePanel(PokemonStyleAuditFixtures.SHOP_ID)));
            CASES.add(new Case("guide", style, 2, () -> {
                ClientGuideCache.INSTANCE.applySync(
                        List.of(ResourceLocation.parse(PokemonStyleAuditFixtures.GUIDE_ID)),
                        List.of(ResourceLocation.parse(PokemonStyleAuditFixtures.GUIDE_ID))
                );
                return new GuideListScreen();
            }));
            CASES.add(new Case("guide-reader", style, 2, () -> {
                ClientGuideCache.INSTANCE.clear();
                return new GuideScreen(GuideRegistry.get(ResourceLocation.parse(PokemonStyleAuditFixtures.GUIDE_ID)), 0, false);
            }));
            CASES.add(new Case("gacha", style, 2, () -> new GachaScreen(PokemonStyleAuditFixtures.GACHA_ID)));
            CASES.add(new Case("config", style, 2, () -> new ArcQuestModConfigScreen(oldScreen)));
            CASES.add(new Case("tracker-layout", style, 2, () -> new ArcQuestTrackerLayoutScreen(oldScreen, 0x2A75BB)));
            CASES.add(new Case("scale-slider", style, 2, () -> {
                Minecraft mc = Minecraft.getInstance();
                var parent = new ArcQuestModConfigScreen(oldScreen);
                parent.init(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
                return new ArcQuestTextConfigScreen(parent, ArcQuestTextTarget.JOURNAL);
            }));
        }
    }

    private static void showCase() {
        Case current = CASES.get(caseIndex);
        HudStyleRegistry.setActiveStyle(current.styleId());
        Minecraft mc = Minecraft.getInstance();
        mc.options.guiScale().set(current.scale());
        mc.resizeDisplay();
        expected = current.screen().get();
        mc.setScreen(expected);
        if (expected instanceof DialogueScreen dialogue) {
            dialogue.mouseClicked(0, 0, 0);
        }
        if (expected instanceof QuestJournalScreen journal) {
            if (current.name().equals("journal-completed")) journal.setCurrentTab(JournalTypes.Tab.COMPLETED);
            if (current.name().equals("journal-failed")) journal.setCurrentTab(JournalTypes.Tab.FAILED);
            String questId = current.styleId().equals(ArcQuestPokemonStyleMod.POKEMON_DAY_ID)
                    ? PokemonStyleAuditFixtures.QUEST_ID : PokemonStyleAuditFixtures.QUEST_ID_2;
            for (int i = 0; i < journal.getCurrentEntries().size(); i++) {
                if (questId.equals(journal.getCurrentEntries().get(i).questId())) {
                    journal.onEntrySelected(i);
                    break;
                }
            }
        }
        if (current.hoverChoice() && expected instanceof DialogueScreen dialogue) {
            pinDialogueFirstChoiceCursor(mc, dialogue);
        } else {
            setMouseGuiPos(mc, expected.width - 2.0, expected.height - 2.0);
        }
        frames = 0;
        captured = false;
        openedNanos = System.nanoTime();
    }

    @SubscribeEvent
    public static void beforeRender(ScreenEvent.Render.Pre event) {
        if (!Boolean.getBoolean("arc_quest_pokemon_style.audit") || finished || event.getScreen() != expected) return;
        Case current = CASES.get(caseIndex);
        if (current.hoverChoice() && expected instanceof DialogueScreen dialogue) {
            pinDialogueFirstChoiceCursor(Minecraft.getInstance(), dialogue);
        }
        // Scenic dark slate backdrop representing the Minecraft viewport behind UI panels
        event.getGuiGraphics().fillGradient(0, 0, expected.width, expected.height, 0xFF1A2538, 0xFF0E1624);
    }

    @SubscribeEvent
    public static void afterRender(ScreenEvent.Render.Post event) {
        if (!Boolean.getBoolean("arc_quest_pokemon_style.audit") || finished || event.getScreen() != expected) return;
        frames++;
        if (captured || frames < 22 || System.nanoTime() - openedNanos < 650_000_000L) return;
        try {
            event.getGuiGraphics().flush();
            Case current = CASES.get(caseIndex);
            String fileName = current.styleId().getPath() + "-" + current.name() + "-scale" + current.scale() + ".png";
            Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots/pokemon-style");
            Files.createDirectories(dir);
            try (NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) {
                image.writeToFile(dir.resolve(fileName));
                if (expected instanceof GeometryProbe) {
                    verifyGeometryPixels(image);
                }
                if (expected instanceof QuestJournalScreen journal) {
                    verifyJournalColors(image, journal, current.styleId().equals(ArcQuestPokemonStyleMod.POKEMON_DAY_ID));
                }
            }
            screenshots++;
            captured = true;
            LOG.info("{} SCREENSHOT {}", MARKER, fileName);
        } catch (Throwable error) {
            finish(error);
        }
    }

    private static void verifyGeometryPixels(NativeImage image) {
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                int x = 12 + col * 96;
                int y = 28 + row * 26;
                int w = SMALL_WIDTHS[row];
                int h = SMALL_HEIGHTS[row];
                for (int dx = -1; dx <= w; dx++) {
                    check(rgbAt(image, x + dx, y - 1) == 0x11151A, "Decoration escaped above bounds at row=" + row + " col=" + col);
                    check(rgbAt(image, x + dx, y + h) == 0x11151A, "Decoration escaped below bounds at row=" + row + " col=" + col);
                }
                for (int dy = -1; dy <= h; dy++) {
                    check(rgbAt(image, x - 1, y + dy) == 0x11151A, "Decoration escaped left of bounds at row=" + row + " col=" + col);
                    check(rgbAt(image, x + w, y + dy) == 0x11151A, "Decoration escaped right of bounds at row=" + row + " col=" + col);
                }
            }
        }
        for (int y = 174; y < 218; y++) {
            for (int x = 10; x < 400; x++) {
                check(rgbAt(image, x, y) == 0x11151A, "Zero/NaN/negative alpha control left visible pixels");
            }
        }
        if (ArcQuestPokemonStyleMod.POKEMON_DAY_ID.equals(HudStyleRegistry.activeStyleId())) {
            boolean hasBrightInk = false;
            boolean hasBlackOutline = false;
            for (int y = 124; y < 137; y++) {
                for (int x = 10; x < 85; x++) {
                    int pixel = rgbAt(image, x, y);
                    hasBrightInk |= pixel == PokemonPalette.PK_YELLOW;
                    hasBlackOutline |= pixel == 0;
                }
            }
            check(hasBrightInk && hasBlackOutline, "Day waypoint lost its original accent or black outline");
        }
    }

    private static void verifyJournalColors(NativeImage image, QuestJournalScreen journal, boolean day) {
        float scale = journal.getUiScale();
        int sample = rgbAt(image, Math.round(13 * scale), Math.round(14 * scale));
        int red = (sample >> 16) & 255, green = (sample >> 8) & 255, blue = sample & 255;
        check(day ? red > Math.max(green, blue) + 40 : blue > Math.max(red, green) + 30,
                "Wrong journal chrome color in " + journal.getCurrentTab() + ": " + Integer.toHexString(sample));
        if (journal.getCurrentTab() == JournalTypes.Tab.ACTIVE) {
            check(journal.getSelectedQuestId() != null, "Expected a quest with a contrasting theme");
            check((journal.getCurrentThemeColor() & 0xFFFFFF) == (day ? PokemonPalette.PK_BLUE : PokemonPalette.PK_RED),
                    "Journal chrome overrode the selected quest theme");
        }
    }

    private static int rgbAt(NativeImage image, int x, int y) {
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        int pixel = image.getPixelRGBA((int) (x * scale), (int) (y * scale));
        return ((pixel & 255) << 16) | (((pixel >> 8) & 255) << 8) | ((pixel >> 16) & 255);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, QuestRuntimeData> activeQuests() throws Exception {
        var f = ClientQuestCache.class.getDeclaredField("activeQuests");
        f.setAccessible(true);
        return (Map<String, QuestRuntimeData>) f.get(ClientQuestCache.INSTANCE);
    }

    private static Object field(Object owner, String name) throws Exception {
        Class<?> type = owner instanceof Class<?> cls ? cls : owner.getClass();
        var f = type.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(owner instanceof Class<?> ? null : owner);
    }

    private static void setMouseGuiPos(Minecraft mc, double guiX, double guiY) {
        try {
            var window = mc.getWindow();
            double screenX = guiX * window.getScreenWidth() / Math.max(1.0, window.getGuiScaledWidth());
            double screenY = guiY * window.getScreenHeight() / Math.max(1.0, window.getGuiScaledHeight());
            var xpos = mc.mouseHandler.getClass().getDeclaredField("xpos");
            var ypos = mc.mouseHandler.getClass().getDeclaredField("ypos");
            xpos.setAccessible(true);
            ypos.setAccessible(true);
            xpos.setDouble(mc.mouseHandler, screenX);
            ypos.setDouble(mc.mouseHandler, screenY);
            GLFW.glfwSetCursorPos(window.getWindow(), screenX, screenY);
        } catch (Throwable ignored) {
        }
    }

    private static void pinDialogueFirstChoiceCursor(Minecraft mc, DialogueScreen dialogue) {
        float uiScale = dialogue.getUiScale();
        int sw = dialogue.getScaledWidth();
        int sh = dialogue.getScaledHeight();
        int choiceW = Math.max(200, Math.min(300, (int) (sw * 0.28f)));
        int rightMargin = Math.max(16, (int) (sw * 0.03f));
        int choiceX = sw - choiceW - rightMargin;
        int totalChoiceH = 3 * (34 + 8) - 8;
        int choiceStartY = (sh - totalChoiceH) / 2 + (sh / 10);
        double guiX = (choiceX + choiceW * 0.5) * uiScale;
        double guiY = (choiceStartY + 17.0) * uiScale;
        setMouseGuiPos(mc, guiX, guiY);
    }

    private static void finish(Throwable failure) {
        if (finished) return;
        finished = true;
        Minecraft mc = Minecraft.getInstance();
        try {
            if (capturedBaseline) {
                HudStyleRegistry.setActiveStyle(originalStyleId);
                ArcQuestConfig.SPEC.save();
                activeQuests().clear();
                activeQuests().putAll(oldActive);
                if (oldDefinitions == null) QuestRegistry.clearClientPresentationSnapshot();
                else QuestRegistry.replaceClientPresentationSnapshot(oldDefinitions);
                ClientGuideCache.INSTANCE.clear();
                ClientTradeCache.INSTANCE.clear();
                mc.options.guiScale().set(oldScale);
                mc.options.pauseOnLostFocus = oldPause;
                mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(oldVolume);
                mc.setScreen(oldScreen);
                mc.resizeDisplay();
                for (var entry : SAVED_FILES.entrySet()) {
                    if (entry.getValue() == null) Files.deleteIfExists(entry.getKey());
                    else Files.write(entry.getKey(), entry.getValue());
                }
            }
        } catch (Throwable restoreError) {
            if (failure == null) failure = restoreError;
            else failure.addSuppressed(restoreError);
        }
        if (failure == null) {
            LOG.info("{} PASS screenshots={} shadersReady={} noWorld=true", MARKER, screenshots, PokemonShaders.isReady());
        } else {
            LOG.error("{} FAIL step={} case={}", MARKER, step, caseIndex, failure);
        }
        mc.stop();
    }

    /** Full component showcase matching the HTML preview (panels, watermark, tabs, buttons, HP bars, Poké Balls). */
    private static final class ControlsShowcaseProbe extends Screen {
        ControlsShowcaseProbe() {
            super(Component.literal("Pokémon Style Controls Showcase"));
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partial) {
            HudStyleRenderer.panel(g, 18, 16, width - 36, height - 32, 1f, 0x2A75BB);
            HudDraw.drawString(g, font, "Arc Quest: Pokémon Style · " + HudStyleRegistry.activeDisplayName().getString(), 32, 28, 0xFFFFFFFF, false);
            HudDraw.drawString(g, font, "Mainline Panels · Skewed Tabs · Capsule Controls · HP Bars · Poké Balls", 32, 42, 0xFF9AA6B2, false);

            // Skewed tabs
            JournalTabStrip.drawTabFace(g, new HudRect(32, 60, 82, 20), true, false, 255, 0x2A75BB);
            g.drawString(font, "主线任务", 46, 66, HudDraw.customStyle().tabTextColor(true, false, 255, 0x2A75BB), true);
            JournalTabStrip.drawTabFace(g, new HudRect(118, 60, 82, 20), false, true, 255, 0xE3350D);
            g.drawString(font, "道馆挑战", 132, 66, HudDraw.customStyle().tabTextColor(false, true, 255, 0xE3350D), false);
            JournalTabStrip.drawTabFace(g, new HudRect(204, 60, 82, 20), false, false, 255, 0x2A75BB);
            g.drawString(font, "图鉴收集", 218, 66, HudDraw.customStyle().tabTextColor(false, false, 255, 0x2A75BB), false);

            // Buttons across themes & actions
            HudStyleRenderer.labeledButton(g, font, Component.literal("追踪任务 / Track"), 32, 90, 114, 22, HudStyleRenderer.Action.PRIMARY, false, true, 1f, 0x2A75BB);
            HudStyleRenderer.labeledButton(g, font, Component.literal("领取奖励 / Claim"), 154, 90, 114, 22, HudStyleRenderer.Action.PRIMARY, true, true, 1f, 0xFFCB05);
            HudStyleRenderer.labeledButton(g, font, Component.literal("返回 / Back"), 276, 90, 92, 22, HudStyleRenderer.Action.SECONDARY, false, true, 1f, 0x2A75BB);
            HudStyleRenderer.labeledButton(g, font, Component.literal("放弃 / Drop"), 376, 90, 92, 22, HudStyleRenderer.Action.DANGER, false, true, 1f, 0xE3350D);
            HudStyleRenderer.labeledButton(g, font, Component.literal("未解锁"), 476, 90, 74, 22, HudStyleRenderer.Action.PRIMARY, false, false, 1f, 0x2A75BB);

            // Search fields & Cards
            HudStyleRenderer.field(g, 32, 122, 165, 22, true, 1f, 0x2A75BB);
            HudDraw.drawString(g, font, "搜索任务或宝可梦...", 42, 129, 0xFF9AA6B2, false);
            HudStyleRenderer.field(g, 206, 122, 165, 22, false, 1f, 0xE3350D);
            HudDraw.drawString(g, font, "筛选分类", 216, 129, 0xFF9AA6B2, false);

            HudStyleRenderer.card(g, 32, 154, 165, 42, true, false, 1f, 0x2A75BB);
            HudDraw.drawString(g, font, "真新镇的启程 (已选中)", 44, 162, 0xFFFFFFFF, false);
            HudDraw.drawString(g, font, "大木博士研究所 · 进行中", 44, 176, 0xFF9AA6B2, false);

            HudStyleRenderer.card(g, 206, 154, 165, 42, false, true, 1f, 0xE3350D);
            HudDraw.drawString(g, font, "常磐道馆挑战 (悬停)", 218, 162, 0xFFFFFFFF, false);
            HudDraw.drawString(g, font, "道馆徽章 · 4/6", 218, 176, 0xFF9AA6B2, false);

            HudStyleRenderer.card(g, 380, 154, 165, 42, false, false, 1f, 0x7C3AED);
            HudDraw.drawString(g, font, "冠军联盟图鉴 (默认)", 392, 162, 0xFFFFFFFF, false);
            HudDraw.drawString(g, font, "图鉴收集 · 12/151", 392, 176, 0xFF9AA6B2, false);

            // HP Progress bars
            HudStyleRenderer.progress(g, 32, 208, 165, 9, 0.82f, 1f, 0xFFFFFF);
            HudStyleRenderer.progress(g, 206, 208, 165, 9, 0.56f, 1f, 0x2A75BB);
            HudStyleRenderer.progress(g, 380, 208, 165, 9, 0.28f, 1f, 0xE3350D);

            // Poké Ball icon showcase (Classic, Great, Ultra, Master, Theme, Pointer, Continue)
            int ballY = 236;
            String[] labels = {"精灵球", "超级球", "高级球", "大师球", "主题球", "导航标"};
            for (int i = 0; i < 6; i++) {
                int bx = 46 + i * 74;
                PokemonShaders.drawPokeBall(g, bx, ballY, 22, 22, i, 0x2A75BB, 0x1B2230, 1f);
                HudDraw.drawString(g, font, labels[i], bx - 4, ballY + 26, 0xFF9AA6B2, false);
            }

            // Arrows + Scrollbar
            HudArrowRenderer.draw(g, 505, 246, HudArrowRenderer.Direction.LEFT, HudDraw.textInk(0xFFFFFFFF));
            HudArrowRenderer.draw(g, 520, 246, HudArrowRenderer.Direction.DOWN, HudDraw.textInk(0xFFFFFFFF));
            HudArrowRenderer.draw(g, 535, 246, HudArrowRenderer.Direction.RIGHT, HudDraw.textInk(0xFFFFFFFF));
            HudDraw.oreScrollbar(g, width - 34, 60, 7, 160, 88, 52, false, 1f, 0x2A75BB);

            // Toast preview at bottom
            new QuestNotificationToast().render(g, font, new QuestToastManager.DisplayToast(
                    QuestToastManager.ToastType.QUEST_ACCEPTED,
                    Component.literal("真新镇的启程 · Pallet Town"),
                    Component.literal("主线任务"),
                    0xE3350D, 1000, false, 1
            ), width, height, 0);
        }
    }

    /** Overlay showcase: 3 Tracker styles + Notification Toast + Splash Card preview. */
    private static final class HudOverlayProbe extends Screen {
        private final QuestTrackerPanel[] trackers = {new QuestTrackerPanel(), new QuestTrackerPanel(), new QuestTrackerPanel()};
        private final QuestNotificationToast toast = new QuestNotificationToast();

        HudOverlayProbe() {
            super(Component.literal("Pokémon HUD Overlay Showcase"));
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partial) {
            for (int i = 0; i < trackers.length; i++) {
                trackers[i].renderPreview(g, width, height, 0,
                        new TrackerLayout.Settings(1, 0.08 + i * 0.44, 0.72), TrackerStyle.values()[i]);
            }
            // Splash card preview centered near top
            g.pose().pushPose();
            int sw = 240, sh = 64;
            g.pose().translate((width - sw) / 2f, 24, 0);
            HudDraw.customStyle().splashCard(g, sw, sh, 1f, 0xE3350D);
            HudDraw.drawString(g, font, "主线任务 · MAIN QUEST", 18, 12, 0xFF9AA6B2, false);
            HudDraw.drawString(g, font, "任务开启 · QUEST STARTED", 18, 26, 0xFFE3350D, false);
            HudDraw.drawString(g, font, "真新镇的启程 / Pallet Town Journey", 18, 41, 0xFFFFFFFF, false);
            g.pose().popPose();

            toast.render(g, font, new QuestToastManager.DisplayToast(
                    QuestToastManager.ToastType.QUEST_ACCEPTED,
                    Component.literal("获得绿色徽章 · Earth Badge"),
                    Component.literal("道馆挑战"),
                    0x2A75BB, 1000, false, 1
            ), width, height, 0);
        }
    }

    /** Strict framebuffer verification for tiny bounds, Poké Ball markers, and zero/NaN/negative alpha exits. */
    private static final class GeometryProbe extends Screen {
        GeometryProbe() {
            super(Component.literal("Pokémon Geometry Bounds Probe"));
        }

        private void drawWaypointLabel(GuiGraphics graphics) {
            var label = Component.literal("Waypoint 42m").getVisualOrderText();
            try {
                var draw = MarkerHudRenderer.class.getDeclaredMethod("drawTextWithBlackOutline",
                        GuiGraphics.class, Font.class, FormattedCharSequence.class, FormattedCharSequence.class,
                        int.class, int.class, int.class, int.class, boolean.class);
                draw.setAccessible(true);
                draw.invoke(null, graphics, font, label, label, 12, 126, PokemonPalette.PK_YELLOW, 255, false);
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("Could not draw Arc Quest waypoint label", error);
            }
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partial) {
            g.fill(0, 0, width, height, 0xFF11151A);
            g.drawString(font, "Pokémon Geometry Bounds & Zero-Alpha Audit", 10, 6, 0xFFFFFFFF, false);
            for (int row = 0; row < 4; row++) {
                for (int col = 0; col < 4; col++) {
                    int x = 12 + col * 96;
                    int y = 28 + row * 26;
                    int w = SMALL_WIDTHS[row];
                    int h = SMALL_HEIGHTS[row];
                    switch (col) {
                        case 0 -> HudStyleRenderer.card(g, x, y, w, h, true, true, 1f, THEMES[col]);
                        case 1 -> HudStyleRenderer.field(g, x, y, w, h, true, 1f, THEMES[col]);
                        case 2 -> HudStyleRenderer.button(g, x, y, w, h, HudStyleRenderer.Action.PRIMARY, true, true, 1f, THEMES[col]);
                        case 3 -> HudStyleRenderer.glassPanel(g, x, y, w, h, 0x8010151B, 1f, THEMES[col]);
                    }
                }
            }
            drawWaypointLabel(g);
            check(HudDraw.currentSurfaceTone() == HudSurfaceTone.PANEL, "Waypoint tone leaked into the next draw");
            for (int i = 0; i < 4; i++) {
                g.pose().pushPose();
                g.pose().translate(30 + i * 96, 148, 0);
                HudStyleRenderer.marker(g, 0xFF000000 | THEMES[i], i % 3, false);
                g.pose().translate(34, 0, 0);
                HudStyleRenderer.marker(g, 0xFF000000 | THEMES[i], 0, true);
                g.pose().popPose();
            }
            for (float alpha : new float[]{0f, Float.NaN, -1f}) {
                HudStyleRenderer.labeledButton(g, font, Component.literal("Hidden"), 12, 178, 80, 20,
                        HudStyleRenderer.Action.PRIMARY, true, true, alpha, THEMES[0]);
                HudStyleRenderer.card(g, 108, 178, 80, 20, true, true, alpha, THEMES[1]);
                HudStyleRenderer.glassAccentPanel(g, 204, 178, 80, 20, 0, alpha, THEMES[2]);
                HudStyleRenderer.field(g, 300, 178, 80, 20, true, alpha, THEMES[3]);
                HudStyleRenderer.progress(g, 12, 205, 80, 6, 0.5f, alpha, THEMES[0]);
            }
        }
    }
}
