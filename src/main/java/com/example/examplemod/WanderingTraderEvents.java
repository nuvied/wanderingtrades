package com.example.examplemod;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

@EventBusSubscriber(modid = wanderingtrades.MODID)
public class WanderingTraderEvents {

    /**
     * Replaces all vanilla Wandering Trader trade pools with a single dynamic listing
     * that reads the live TOML config whenever a new Wandering Trader generates its offers.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().clear();
        event.getRareTrades().clear();
        // WanderingTrader.updateTrades() requires at least 1 entry in the rare pool
        // (it calls random.nextInt(rare.length)). Our dynamic listing populates the
        // trader's offers directly from the current TOML config and returns null.
        event.getRareTrades().add(new ConfiguredTradesListing());
    }

    private static class ConfiguredTradesListing implements VillagerTrades.ItemListing {
        @Override
        @Nullable
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            if (!(trader instanceof AbstractVillager villager)) {
                return null;
            }

            int defaultMaxUses = Config.DEFAULT_MAX_USES.getAsInt();
            int defaultXp = Config.DEFAULT_XP.getAsInt();
            float defaultMultiplier = (float) Config.DEFAULT_PRICE_MULTIPLIER.getAsDouble();
            boolean randomize = Config.RANDOMIZE_TRADES.getAsBoolean();

            MerchantOffers offers = villager.getOffers();

            // 1. Common trades (seeds, leather, etc.)
            addFromPool(
                    offers,
                    Config.getParsedCommonTrades(),
                    Config.MAX_TRADES_PER_TRADER.getAsInt(),
                    randomize,
                    random,
                    defaultMaxUses,
                    defaultXp,
                    defaultMultiplier
            );

            // 2. Occasional trades (e.g., spawn eggs)
            double occasionalChance = Config.OCCASIONAL_TRADE_CHANCE.getAsDouble();
            int maxOccasional = Config.MAX_OCCASIONAL_TRADES.getAsInt();
            if (maxOccasional > 0 && occasionalChance > 0.0 && random.nextDouble() < occasionalChance) {
                addFromPool(
                        offers,
                        Config.getParsedOccasionalTrades(),
                        maxOccasional,
                        randomize,
                        random,
                        defaultMaxUses,
                        defaultXp,
                        defaultMultiplier
                );
            }

            // 3. Very rare trades (e.g., tools)
            double rareChance = Config.RARE_TRADE_CHANCE.getAsDouble();
            int maxRare = Config.MAX_RARE_TRADES.getAsInt();
            if (maxRare > 0 && rareChance > 0.0 && random.nextDouble() < rareChance) {
                addFromPool(
                        offers,
                        Config.getParsedRareTrades(),
                        maxRare,
                        randomize,
                        random,
                        defaultMaxUses,
                        defaultXp,
                        defaultMultiplier
                );
            }

            // Return null so WanderingTrader.updateTrades() does not append an extra offer.
            return null;
        }

        private static void addFromPool(
                MerchantOffers offers,
                List<CustomTrade> trades,
                int maxCount,
                boolean randomize,
                RandomSource random,
                int defaultMaxUses,
                int defaultXp,
                float defaultMultiplier
        ) {
            if (trades.isEmpty()) {
                return;
            }

            List<CustomTrade> pool = new ArrayList<>(trades);
            if (randomize) {
                for (int i = pool.size() - 1; i > 0; i--) {
                    int swapIdx = random.nextInt(i + 1);
                    CustomTrade tmp = pool.get(i);
                    pool.set(i, pool.get(swapIdx));
                    pool.set(swapIdx, tmp);
                }
            }

            int limit = maxCount > 0 ? Math.min(maxCount, pool.size()) : pool.size();
            int added = 0;

            for (CustomTrade trade : pool) {
                if (added >= limit) {
                    break;
                }
                Optional<MerchantOffer> offer = trade.toMerchantOffer(defaultMaxUses, defaultXp, defaultMultiplier);
                if (offer.isPresent()) {
                    offers.add(offer.get());
                    added++;
                }
            }
        }
    }
}
