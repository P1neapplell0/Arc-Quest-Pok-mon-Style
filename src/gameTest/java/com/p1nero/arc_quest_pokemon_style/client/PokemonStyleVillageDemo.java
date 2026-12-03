package com.p1nero.arc_quest_pokemon_style.client;

import com.p1nero.arc_quest_pokemon_style.ArcQuestPokemonStyleMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.arcadia.arc_quest.api.event.registry.ArcQuestRegistrationEvent;
import org.arcadia.arc_quest.dialogue.api.DialogueContext;
import org.arcadia.arc_quest.dialogue.api.DialogueText;
import org.arcadia.arc_quest.dialogue.builder.DialogueTreeBuilder;
import org.arcadia.arc_quest.dialogue.runtime.DialogueSessionManager;
import org.arcadia.arc_quest.quest.builder.ObjectiveBuilder;
import org.arcadia.arc_quest.quest.builder.PhaseBuilder;
import org.arcadia.arc_quest.quest.builder.QuestBuilder;

@EventBusSubscriber(modid = ArcQuestPokemonStyleMod.MOD_ID, value = Dist.CLIENT)
public final class PokemonStyleVillageDemo {
    static final String WORLD = "村口委托站";
    static final String NPC_NAME = "村口管理员";
    private static final String NPC_TAG = "pokemon_style_demo_keeper";
    private static final String SETUP_TAG = "pokemon_style_demo_setup";
    private static final String PREFIX = ArcQuestPokemonStyleMod.MOD_ID + ":demo_";
    private static final String DIALOGUE = PREFIX + "keeper";
    static final String SUPPLIES = PREFIX + "supplies";
    private static final String LANTERN = PREFIX + "lantern";

    private PokemonStyleVillageDemo() {
    }

    static boolean enabled() {
        return Boolean.getBoolean("arc_quest_pokemon_style.demo");
    }

    @SubscribeEvent
    public static void registerQuests(ArcQuestRegistrationEvent.Quest event) {
        if (!enabled()) return;
        event.register(QuestBuilder.create(SUPPLIES)
                .displayName("出发前的补给")
                .description("村口的补给箱快空了。收集苹果，再做些火把，给下一位出发的旅人留些补给。")
                .themeColor(0x3D85B8)
                .canBeAutoTrack(false)
                .phase(PhaseBuilder.create("packing").displayName("整理行囊")
                        .objective(ObjectiveBuilder.collect(Items.APPLE, 3).id("apples").display("收集苹果"))
                        .objective(ObjectiveBuilder.craft(Items.TORCH, 4).id("torches").display("制作火把")))
                .build());
        event.register(QuestBuilder.create(LANTERN)
                .displayName("给村口留一盏灯")
                .description("沿路的火把只能照亮一步。做一盏灯笼，让晚归的人也能找到村口。")
                .themeColor(0xC8893E)
                .canBeAutoTrack(false)
                .phase(PhaseBuilder.create("lighting").displayName("点亮归途")
                        .objective(ObjectiveBuilder.craft(Items.LANTERN, 1).id("lantern").display("制作灯笼")))
                .build());
    }

    @SubscribeEvent
    public static void registerDialogue(ArcQuestRegistrationEvent.Dialogue event) {
        if (!enabled()) return;
        event.register(DialogueTreeBuilder.create(DIALOGUE)
                .npc(DialogueText.literal(NPC_NAME))
                .repeatable(true)
                .startNode("welcome")
                .node("welcome")
                .say("要出远门吗？村口的补给箱快空了，路灯也该换了。你愿意搭把手吗？", "greeting")
                .choice("supplies", DialogueText.literal("我来准备补给"), choice -> choice.startQuest(SUPPLIES).close())
                .choice("lantern", DialogueText.literal("我来做一盏灯笼"), choice -> choice.startQuest(LANTERN).close())
                .choice("later", DialogueText.literal("我待会儿再来"), choice -> choice.close())
                .build());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (startDialogue(event, event.getTarget())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void interactAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (startDialogue(event, event.getTarget())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean startDialogue(PlayerInteractEvent event, Entity target) {
        if (!enabled() || event.getHand() != InteractionHand.MAIN_HAND
                || !(target instanceof Villager) || !target.getTags().contains(NPC_TAG)
                || !(event.getEntity() instanceof ServerPlayer player)) return false;
        DialogueSessionManager.INSTANCE.startDialogue(player, target, DIALOGUE, new DialogueContext());
        return true;
    }

    @SubscribeEvent
    public static void populateWorld(PlayerEvent.PlayerLoggedInEvent event) {
        if (!enabled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        var server = player.server;
        if (!WORLD.equals(server.getWorldData().getLevelName())) return;
        var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        if (!player.getTags().contains(SETUP_TAG)) {
            for (String command : new String[]{
                    "time set 2000", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false",
                    "gamerule doMobSpawning false", "weather clear",
                    "fill -5 -61 -5 5 -61 7 minecraft:coarse_dirt",
                    "fill -2 -61 -5 2 -61 7 minecraft:dirt_path",
                    "fill -3 -61 -3 3 -61 1 minecraft:spruce_planks",
                    "fill -3 -60 0 -3 -57 0 minecraft:stripped_spruce_log[axis=y]",
                    "fill 3 -60 0 3 -57 0 minecraft:stripped_spruce_log[axis=y]",
                    "fill -3 -60 -3 -3 -57 -3 minecraft:stripped_spruce_log[axis=y]",
                    "fill 3 -60 -3 3 -57 -3 minecraft:stripped_spruce_log[axis=y]",
                    "fill -4 -56 -4 4 -56 1 minecraft:spruce_slab[type=bottom]",
                    "fill -3 -55 -3 3 -55 0 minecraft:spruce_slab[type=bottom]",
                    "fill -2 -60 -3 2 -59 -3 minecraft:barrel[facing=south]",
                    "item replace block 0 -59 -3 container.0 with minecraft:apple 3",
                    "item replace block 0 -59 -3 container.1 with minecraft:coal 1",
                    "item replace block 0 -59 -3 container.2 with minecraft:stick 1",
                    "item replace block 0 -59 -3 container.3 with minecraft:iron_nugget 8",
                    "setblock -2 -57 0 minecraft:lantern[hanging=true]",
                    "setblock 2 -57 0 minecraft:lantern[hanging=true]",
                    "setblock -2 -60 -1 minecraft:hay_block",
                    "setblock 2 -60 -1 minecraft:crafting_table",
                    "setblock -3 -60 2 minecraft:composter[level=8]",
                    "setblock 3 -60 2 minecraft:flower_pot",
                    "summon minecraft:villager 0.5 -60 0.5 {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[0f,0f],VillagerData:{type:\"minecraft:plains\",profession:\"minecraft:librarian\",level:1},CustomName:'{\"text\":\"" + NPC_NAME + "\"}',Tags:[\"" + NPC_TAG + "\"]}",
                    "tp @s 0.5 -60 3.4 180 0"
            }) server.getCommands().performPrefixedCommand(source, command);
            player.addTag(SETUP_TAG);
        }
    }
}
