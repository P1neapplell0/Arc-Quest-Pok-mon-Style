package com.p1nero.arc_quest_pokemon_style.client;

import com.p1nero.arc_quest_pokemon_style.ArcQuestPokemonStyleMod;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.arcadia.arc_quest.api.event.registry.ArcQuestRegistrationEvent;
import org.arcadia.arc_quest.guide.builder.GuideBuilder;
import org.arcadia.arc_quest.guide.builder.GuidePageBuilder;
import org.arcadia.arc_quest.quest.builder.ObjectiveBuilder;
import org.arcadia.arc_quest.quest.builder.PhaseBuilder;
import org.arcadia.arc_quest.quest.builder.QuestBuilder;
import org.arcadia.arc_quest.trade.api.TradeCategory;
import org.arcadia.arc_quest.trade.builder.TradeEntryBuilder;
import org.arcadia.arc_quest.trade.builder.TradeShopBuilder;
import org.arcadia.arc_quest.trade.gacha.api.GachaItem;
import org.arcadia.arc_quest.trade.gacha.builder.GachaShopBuilder;
import org.arcadia.arc_quest.trade.offer.ItemTradeOffer;

@EventBusSubscriber(modid = ArcQuestPokemonStyleMod.MOD_ID, value = Dist.CLIENT)
public final class PokemonStyleAuditFixtures {
    public static final String QUEST_ID = "arc_quest_pokemon_style:pokemon_audit_quest";
    public static final String QUEST_ID_2 = "arc_quest_pokemon_style:pokemon_audit_gym";
    public static final String SHOP_ID = "arc_quest_pokemon_style:pokemart_audit";
    public static final String GACHA_ID = "arc_quest_pokemon_style:pokemart_audit_gacha";
    public static final String GUIDE_ID = "arc_quest_pokemon_style:trainer_guide_audit";

    private PokemonStyleAuditFixtures() {
    }

    private static boolean enabled() {
        return Boolean.getBoolean("arc_quest_pokemon_style.audit");
    }

    @SubscribeEvent
    public static void quests(ArcQuestRegistrationEvent.Quest event) {
        if (!enabled()) return;
        event.register(QuestBuilder.create(QUEST_ID)
                .displayName("真新镇的启程 / Pallet Town Journey")
                .description("前往大木博士研究所领取图鉴与精灵球，开启你的冠军联盟挑战之旅。\nVisit Prof. Oak's Lab to receive your Pokédex and Poké Balls.")
                .themeColor(0x2A75BB)
                .canBeAutoTrack(false)
                .phase(PhaseBuilder.create("starter")
                        .displayName("领取最初的伙伴")
                        .objective(ObjectiveBuilder.collect(Items.APPLE, 10).id("berries").display("采集树果补给 / Gather Berries"))
                        .objective(ObjectiveBuilder.craft(Items.COMPASS, 1).id("dex").display("校准洛托姆图鉴 / Calibrate Rotom Dex"))
                        .objective(ObjectiveBuilder.offer(Items.EMERALD, 3).id("badges").display("向道馆提交挑战书 / Present Challenge")))
                .build());

        event.register(QuestBuilder.create(QUEST_ID_2)
                .displayName("常磐道馆挑战 / Viridian Gym Challenge")
                .description("击败馆主并赢得绿色徽章。\nDefeat the Gym Leader to earn the Earth Badge.")
                .themeColor(0xE3350D)
                .canBeAutoTrack(false)
                .phase(PhaseBuilder.create("battle")
                        .displayName("挑战道馆训练家")
                        .objective(ObjectiveBuilder.collect(Items.GOLD_INGOT, 6).id("tokens").display("收集联盟点数 / Collect League Points")))
                .build());
    }

    @SubscribeEvent
    public static void guides(ArcQuestRegistrationEvent.Guide event) {
        if (!enabled()) return;
        event.register(GuideBuilder.create(GUIDE_ID)
                .title("训练家手册 · Guide")
                .icon(Items.BOOK)
                .summary("宝可梦世界探索指南：精灵球捕获、属性克制与友好商店补给。")
                .page(GuidePageBuilder.create().description(
                        "欢迎来到训练家手册！\n使用不同种类的精灵球可以提升捕获成功率，记得随时在友好商店补充伤药与精灵球。\n\nWelcome to the Trainer's Handbook! Stock up at the Poké Mart before challenging a Gym."))
                .page(GuidePageBuilder.create().description(
                        "按下任务键可查看当前主线与道馆进度，右侧追踪器会自动同步剩余目标数量。"))
                .build());
    }

    @SubscribeEvent
    public static void trades(ArcQuestRegistrationEvent.Trade event) {
        if (!enabled()) return;
        var balls = TradeCategory.of("pokeballs", "精灵球专区");
        var healing = TradeCategory.of("healing", "伤药补给");
        var builder = TradeShopBuilder.create(SHOP_ID)
                .displayName("友好商店 / Poké Mart")
                .category(balls)
                .category(healing);
        Item[] items = {Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.POTION, Items.EXPERIENCE_BOTTLE, Items.AMETHYST_SHARD};
        for (int i = 0; i < items.length; i++) {
            builder.entry(TradeEntryBuilder.create("mart_" + i)
                    .category(i < 3 ? balls : healing)
                    .displayName(items[i].getDescription())
                    .rewardItem(items[i], i + 1));
        }
        event.register(builder.build());
    }

    @SubscribeEvent
    public static void gacha(ArcQuestRegistrationEvent.Gacha event) {
        if (!enabled()) return;
        var builder = GachaShopBuilder.create(GACHA_ID, Component.literal("联盟扭蛋机 / League Capsule"))
                .pitySystem(10, GachaItem.Rarity.LEGENDARY, true)
                .drawCost(new ItemTradeOffer(Items.EMERALD, 1, false));
        Item[] items = {Items.APPLE, Items.IRON_INGOT, Items.DIAMOND, Items.GOLDEN_APPLE, Items.NETHERITE_INGOT};
        int[] colors = {0xFF94A3B8, 0xFF22C55E, 0xFF2A75BB, 0xFF8B5CF6, 0xFFFFCB05};
        for (int i = 0; i < items.length; i++) {
            var rarity = GachaItem.Rarity.values()[i];
            builder.rarityConfig(rarity, colors[i], null);
            builder.addItem("capsule_" + i, new ItemStack(items[i]), 10, rarity);
        }
        builder.buildAndRegister();
    }
}
