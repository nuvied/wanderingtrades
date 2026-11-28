package com.example.examplemod;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final List<String> DEFAULT_TRADES = List.of(
            // Leather
            "minecraft:emerald*5 -> minecraft:leather*1",

            // Farmer's Delight seeds/crops (9 iron ingots or 4 gold ingots per 1 seed)
            "minecraft:iron_ingot*9 -> farmersdelight:cabbage_seeds*1",
            "minecraft:gold_ingot*4 -> farmersdelight:cabbage_seeds*1",
            "minecraft:iron_ingot*9 -> farmersdelight:tomato_seeds*1",
            "minecraft:gold_ingot*4 -> farmersdelight:tomato_seeds*1",
            "minecraft:iron_ingot*9 -> farmersdelight:rice*1",
            "minecraft:gold_ingot*4 -> farmersdelight:rice*1",
            "minecraft:iron_ingot*9 -> farmersdelight:onion*1",
            "minecraft:gold_ingot*4 -> farmersdelight:onion*1",

            // [Let's Do] Farm & Charm seeds/crops (9 iron ingots or 4 gold ingots per 1 seed)
            "minecraft:iron_ingot*9 -> farm_and_charm:barley_seeds*1",
            "minecraft:gold_ingot*4 -> farm_and_charm:barley_seeds*1",
            "minecraft:iron_ingot*9 -> farm_and_charm:kernels*1",
            "minecraft:gold_ingot*4 -> farm_and_charm:kernels*1",
            "minecraft:iron_ingot*9 -> farm_and_charm:oat_seeds*1",
            "minecraft:gold_ingot*4 -> farm_and_charm:oat_seeds*1",
            "minecraft:iron_ingot*9 -> farm_and_charm:strawberry_seeds*1",
            "minecraft:gold_ingot*4 -> farm_and_charm:strawberry_seeds*1",
            "minecraft:iron_ingot*9 -> farm_and_charm:tomato_seeds*1",
            "minecraft:gold_ingot*4 -> farm_and_charm:tomato_seeds*1",
            "minecraft:iron_ingot*9 -> farm_and_charm:lettuce_seeds*1",
            "minecraft:gold_ingot*4 -> farm_and_charm:lettuce_seeds*1"
    );

    private static final List<String> DEFAULT_OCCASIONAL_TRADES = List.of(
            "minecraft:gold_ingot*10 -> minecraft:cow_spawn_egg*1 | 2",
            "minecraft:gold_ingot*10 -> minecraft:sheep_spawn_egg*1 | 2",
            "minecraft:gold_ingot*10 -> minecraft:pig_spawn_egg*1 | 2",
            "minecraft:gold_ingot*10 -> minecraft:chicken_spawn_egg*1 | 2",
            "minecraft:gold_ingot*10 -> minecraft:rabbit_spawn_egg*1 | 2",
            "minecraft:gold_ingot*10 -> minecraft:horse_spawn_egg*1 | 2",
            "minecraft:gold_ingot*10 -> minecraft:bee_spawn_egg*1 | 2",
            "minecraft:gold_ingot*10 -> minecraft:wolf_spawn_egg*1 | 2"
    );

    private static final List<String> DEFAULT_RARE_TRADES = List.of(
            "minecraft:emerald*5 -> minecraft:iron_axe*1 | 1 | 5",
            "minecraft:emerald*5 -> minecraft:iron_pickaxe*1 | 1 | 5",
            "minecraft:emerald*5 -> minecraft:iron_shovel*1 | 1 | 5",
            "minecraft:emerald*5 -> minecraft:iron_hoe*1 | 1 | 5",
            "minecraft:emerald*6 -> farmersdelight:iron_knife*1 | 1 | 5",
            "minecraft:emerald*16 -> minecraft:diamond_pickaxe*1 | 1 | 10",
            "minecraft:emerald*16 -> minecraft:diamond_axe*1 | 1 | 10",
            "minecraft:emerald*12 -> minecraft:diamond_shovel*1 | 1 | 10",
            "minecraft:emerald*12 -> minecraft:diamond_hoe*1 | 1 | 10",
            "minecraft:emerald*14 -> farmersdelight:diamond_knife*1 | 1 | 10"
    );

    public static final ModConfigSpec.ConfigValue<List<? extends String>> TRADES = BUILDER
            .comment(
                    "Common Wandering Trader trades (replaces all vanilla trades).",
                    "Format: buy1[*count] [+ buy2[*count]] -> sell[*count] [| maxUses [| xp [| priceMultiplier]]]",
                    "  - Supports 1-item or 2-item purchase costs separated by '+'.",
                    "  - Item counts are optional (default: 1, range: 1-64) and work with modded item IDs.",
                    "  - Optional trailing values after '|' override defaultMaxUses, defaultXp, and defaultPriceMultiplier."
            )
            .defineListAllowEmpty(
                    "trades",
                    DEFAULT_TRADES,
                    () -> "minecraft:emerald*1 -> minecraft:diamond*1",
                    Config::validateTradeEntry
            );

    public static final ModConfigSpec.IntValue MAX_TRADES_PER_TRADER = BUILDER
            .comment("Maximum number of common trades each Wandering Trader offers. Set to 0 to offer all configured common trades.")
            .defineInRange("maxTradesPerTrader", 5, 0, 64);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> OCCASIONAL_TRADES = BUILDER
            .comment(
                    "Occasional Wandering Trader trades (e.g., spawn eggs) offered only sometimes based on occasionalTradeChance.",
                    "Uses the same trade string format as 'trades'."
            )
            .defineListAllowEmpty(
                    "occasionalTrades",
                    DEFAULT_OCCASIONAL_TRADES,
                    () -> "minecraft:gold_ingot*10 -> minecraft:sheep_spawn_egg*1 | 2",
                    Config::validateTradeEntry
            );

    public static final ModConfigSpec.DoubleValue OCCASIONAL_TRADE_CHANCE = BUILDER
            .comment("Chance (0.0 to 1.0) that a newly spawned Wandering Trader includes offers from occasionalTrades (e.g., 0.35 = 35%).")
            .defineInRange("occasionalTradeChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue MAX_OCCASIONAL_TRADES = BUILDER
            .comment("Maximum number of occasional trades added when occasionalTradeChance triggers.")
            .defineInRange("maxOccasionalTrades", 1, 0, 64);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> RARE_TRADES = BUILDER
            .comment(
                    "Very rare Wandering Trader trades (e.g., tools) offered rarely based on rareTradeChance.",
                    "Uses the same trade string format as 'trades'."
            )
            .defineListAllowEmpty(
                    "rareTrades",
                    DEFAULT_RARE_TRADES,
                    () -> "minecraft:emerald*5 -> minecraft:iron_axe*1 | 1 | 5",
                    Config::validateTradeEntry
            );

    public static final ModConfigSpec.DoubleValue RARE_TRADE_CHANCE = BUILDER
            .comment("Chance (0.0 to 1.0) that a newly spawned Wandering Trader includes offers from rareTrades (e.g., 0.10 = 10%).")
            .defineInRange("rareTradeChance", 0.10, 0.0, 1.0);

    public static final ModConfigSpec.IntValue MAX_RARE_TRADES = BUILDER
            .comment("Maximum number of rare trades added when rareTradeChance triggers.")
            .defineInRange("maxRareTrades", 1, 0, 64);

    public static final ModConfigSpec.BooleanValue RANDOMIZE_TRADES = BUILDER
            .comment("If true, shuffles each trade pool before selecting offers for a newly spawned Wandering Trader.")
            .define("randomizeTrades", true);

    public static final ModConfigSpec.IntValue DEFAULT_MAX_USES = BUILDER
            .comment("Default maximum number of times a trade can be used when not specified in the trade entry.")
            .defineInRange("defaultMaxUses", 12, 1, 999);

    public static final ModConfigSpec.IntValue DEFAULT_XP = BUILDER
            .comment("Default XP rewarded per trade when not specified in the trade entry.")
            .defineInRange("defaultXp", 1, 0, 1000);

    public static final ModConfigSpec.DoubleValue DEFAULT_PRICE_MULTIPLIER = BUILDER
            .comment("Default price multiplier for trades when not specified in the trade entry.")
            .defineInRange("defaultPriceMultiplier", 0.05, 0.0, 10.0);

    static final ModConfigSpec SPEC = BUILDER.build();

    private static boolean validateTradeEntry(final Object obj) {
        return obj instanceof String raw && CustomTrade.parse(raw).isPresent();
    }

    public static List<CustomTrade> getParsedCommonTrades() {
        return parseTradeList(TRADES.get());
    }

    public static List<CustomTrade> getParsedOccasionalTrades() {
        return parseTradeList(OCCASIONAL_TRADES.get());
    }

    public static List<CustomTrade> getParsedRareTrades() {
        return parseTradeList(RARE_TRADES.get());
    }

    private static List<CustomTrade> parseTradeList(List<? extends String> entries) {
        List<CustomTrade> parsed = new ArrayList<>();
        for (String entry : entries) {
            Optional<CustomTrade> trade = CustomTrade.parse(entry);
            if (trade.isPresent()) {
                parsed.add(trade.get());
            } else {
                wanderingtrades.LOGGER.warn("Ignoring malformed custom trade entry: '{}'", entry);
            }
        }
        return parsed;
    }
}
