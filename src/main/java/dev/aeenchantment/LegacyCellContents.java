package dev.aeenchantment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import appeng.api.ids.AEComponents;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.world.item.ItemStack;

final class LegacyCellContents {
    private LegacyCellContents() {
    }

    static boolean blocksInsertion(ItemStack cell, AEKey key) {
        return isLegacyKey(key) || hasLegacyKeys(cell.get(AEComponents.STORAGE_CELL_INV));
    }

    static void migrate(ItemStack cell, long capacity, int bytesPerType) {
        var stored = cell.get(AEComponents.STORAGE_CELL_INV);
        if (hasLegacyKeys(stored) && !migrateContents(cell, stored, capacity, bytesPerType)) {
            return;
        }

        var config = cell.get(AEComponents.STORAGE_CELL_CONFIG_INV);
        if (hasLegacyKeys(config)) {
            var updated = new ArrayList<>(config);
            updated.replaceAll(entry -> entry != null && entry.what() instanceof EnchantmentKey key
                    ? new GenericStack(key.dropSecondary(), entry.amount())
                    : entry);
            cell.set(AEComponents.STORAGE_CELL_CONFIG_INV, updated);
        }
    }

    private static boolean migrateContents(ItemStack cell, List<GenericStack> stored, long capacity, int bytesPerType) {
        var totals = new LinkedHashMap<EnchantmentKey, Long>();
        long freeBytes = capacity;
        for (var entry : stored) {
            if (entry == null || !(entry.what() instanceof EnchantmentKey key)
                    || entry.amount() <= 0 || key.level() >= Long.SIZE) {
                return false;
            }
            var canonical = key.dropSecondary();
            long previous = totals.getOrDefault(canonical, 0L);
            if (previous == 0) {
                freeBytes -= bytesPerType;
            }
            // Preserve the original balances in cells saved before points started at 32.
            long units = 1L << (key.level() - 1);
            if (entry.amount() > freeBytes / units) {
                // Keep the entire legacy inventory when the new balance would exceed its capacity.
                return false;
            }
            long amount = entry.amount() * units;
            totals.put(canonical, previous + amount);
            freeBytes -= amount;
        }

        var migrated = totals.entrySet().stream()
                .map(entry -> new GenericStack(entry.getKey(), entry.getValue()))
                .toList();
        cell.set(AEComponents.STORAGE_CELL_INV, migrated);
        return true;
    }

    private static boolean hasLegacyKeys(List<GenericStack> entries) {
        if (entries == null) {
            return false;
        }
        for (var entry : entries) {
            if (entry != null && isLegacyKey(entry.what())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isLegacyKey(AEKey key) {
        return key instanceof EnchantmentKey enchantment && enchantment.level() != 1;
    }
}
