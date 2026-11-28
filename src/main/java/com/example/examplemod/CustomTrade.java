package com.example.examplemod;

import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * Represents a single configurable Wandering Trader offer parsed from the TOML config.
 *
 * <p>Supported string syntax:
 * <pre>
 * buy1[*count] [+ buy2[*count]] -> sell[*count] [| maxUses [| xp [| priceMultiplier]]]
 * </pre>
 *
 * <p>Examples:
 * <ul>
 *   <li>{@code minecraft:emerald*5 -> minecraft:diamond*1}</li>
 *   <li>{@code minecraft:emerald*8 + minecraft:book*1 -> minecraft:name_tag*1}</li>
 *   <li>{@code minecraft:cobblestone*64 -> minecraft:emerald*1 | 16 | 2 | 0.05}</li>
 * </ul>
 */
public record CustomTrade(
        ItemSpec buyA,
        @Nullable ItemSpec buyB,
        ItemSpec sell,
        @Nullable Integer maxUses,
        @Nullable Integer xp,
        @Nullable Float priceMultiplier
) {
    public record ItemSpec(ResourceLocation itemId, int count) {}

    /**
     * Parses a trade string into a {@link CustomTrade}, or returns {@link Optional#empty()} if invalid.
     */
    public static Optional<CustomTrade> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return Optional.empty();
        }

        // Split optional metadata separated by '|'
        String[] metaParts = trimmed.split("\\|");
        if (metaParts.length > 4) {
            return Optional.empty();
        }

        // Parse main trade expression: "<buy> -> <sell>"
        String[] arrowParts = metaParts[0].split("->");
        if (arrowParts.length != 2) {
            return Optional.empty();
        }

        String buySection = arrowParts[0].trim();
        String sellSection = arrowParts[1].trim();
        if (buySection.isEmpty() || sellSection.isEmpty()) {
            return Optional.empty();
        }

        // Parse 1 or 2 purchase items separated by '+'
        String[] buyParts = buySection.split("\\+");
        if (buyParts.length < 1 || buyParts.length > 2) {
            return Optional.empty();
        }

        Optional<ItemSpec> buyA = parseItemSpec(buyParts[0]);
        if (buyA.isEmpty()) {
            return Optional.empty();
        }

        ItemSpec buyB = null;
        if (buyParts.length == 2) {
            Optional<ItemSpec> parsedBuyB = parseItemSpec(buyParts[1]);
            if (parsedBuyB.isEmpty()) {
                return Optional.empty();
            }
            buyB = parsedBuyB.get();
        }

        Optional<ItemSpec> sell = parseItemSpec(sellSection);
        if (sell.isEmpty()) {
            return Optional.empty();
        }

        Integer maxUses = null;
        Integer xp = null;
        Float priceMultiplier = null;

        try {
            if (metaParts.length >= 2 && !metaParts[1].trim().isEmpty()) {
                int parsed = Integer.parseInt(metaParts[1].trim());
                if (parsed < 1) {
                    return Optional.empty();
                }
                maxUses = parsed;
            }
            if (metaParts.length >= 3 && !metaParts[2].trim().isEmpty()) {
                int parsed = Integer.parseInt(metaParts[2].trim());
                if (parsed < 0) {
                    return Optional.empty();
                }
                xp = parsed;
            }
            if (metaParts.length >= 4 && !metaParts[3].trim().isEmpty()) {
                float parsed = Float.parseFloat(metaParts[3].trim());
                if (parsed < 0.0f || Float.isNaN(parsed) || Float.isInfinite(parsed)) {
                    return Optional.empty();
                }
                priceMultiplier = parsed;
            }
        } catch (NumberFormatException e) {
            return Optional.empty();
        }

        return Optional.of(new CustomTrade(buyA.get(), buyB, sell.get(), maxUses, xp, priceMultiplier));
    }

    private static Optional<ItemSpec> parseItemSpec(String raw) {
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return Optional.empty();
        }

        String idPart;
        int count = 1;

        int starIdx = trimmed.lastIndexOf('*');
        if (starIdx != -1) {
            idPart = trimmed.substring(0, starIdx).trim();
            String countPart = trimmed.substring(starIdx + 1).trim();
            try {
                count = Integer.parseInt(countPart);
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
        } else {
            idPart = trimmed;
        }

        if (count < 1 || count > 64) {
            return Optional.empty();
        }

        ResourceLocation id = ResourceLocation.tryParse(idPart);
        if (id == null) {
            return Optional.empty();
        }

        return Optional.of(new ItemSpec(id, count));
    }

    /**
     * Resolves item IDs from {@link BuiltInRegistries#ITEM} and builds a {@link MerchantOffer}.
     * Returns {@link Optional#empty()} and logs a warning if any item ID is unknown or air.
     */
    public Optional<MerchantOffer> toMerchantOffer(int defaultMaxUses, int defaultXp, float defaultPriceMultiplier) {
        Item itemBuyA = resolveItem(this.buyA.itemId());
        if (itemBuyA == null) {
            wanderingtrades.LOGGER.warn("Skipping custom trade: unknown or air buy item '{}'", this.buyA.itemId());
            return Optional.empty();
        }

        Optional<ItemCost> costB = Optional.empty();
        if (this.buyB != null) {
            Item itemBuyB = resolveItem(this.buyB.itemId());
            if (itemBuyB == null) {
                wanderingtrades.LOGGER.warn("Skipping custom trade: unknown or air second buy item '{}'", this.buyB.itemId());
                return Optional.empty();
            }
            int clampedCountB = Math.min(this.buyB.count(), itemBuyB.getDefaultMaxStackSize());
            costB = Optional.of(new ItemCost(itemBuyB, clampedCountB));
        }

        Item itemSell = resolveItem(this.sell.itemId());
        if (itemSell == null) {
            wanderingtrades.LOGGER.warn("Skipping custom trade: unknown or air sell item '{}'", this.sell.itemId());
            return Optional.empty();
        }

        int clampedCountA = Math.min(this.buyA.count(), itemBuyA.getDefaultMaxStackSize());
        int clampedSellCount = Math.min(this.sell.count(), itemSell.getDefaultMaxStackSize());

        ItemCost costA = new ItemCost(itemBuyA, clampedCountA);
        ItemStack result = new ItemStack(itemSell, clampedSellCount);

        int resolvedMaxUses = this.maxUses != null ? this.maxUses : defaultMaxUses;
        int resolvedXp = this.xp != null ? this.xp : defaultXp;
        float resolvedMultiplier = this.priceMultiplier != null ? this.priceMultiplier : defaultPriceMultiplier;

        return Optional.of(new MerchantOffer(costA, costB, result, resolvedMaxUses, resolvedXp, resolvedMultiplier));
    }

    @Nullable
    private static Item resolveItem(ResourceLocation id) {
        if (!BuiltInRegistries.ITEM.containsKey(id)) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR ? null : item;
    }
}
