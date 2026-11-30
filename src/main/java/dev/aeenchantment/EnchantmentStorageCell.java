package dev.aeenchantment;

import appeng.api.stacks.AEKey;
import appeng.items.storage.BasicStorageCell;
import net.minecraft.world.item.ItemStack;

final class EnchantmentStorageCell extends BasicStorageCell {
    EnchantmentStorageCell(Properties properties, StorageTiers.CellTier tier) {
        super(properties.stacksTo(1), tier.idleDrain(), tier.capacityKiB(), tier.bytesPerType(),
                StorageTiers.CELL_TYPES, EnchantmentKey.TYPE);
    }

    @Override
    public void verifyComponentsAfterLoad(ItemStack stack) {
        super.verifyComponentsAfterLoad(stack);
        LegacyCellContents.migrate(stack, getBytes(stack), getBytesPerType(stack));
    }

    @Override
    public boolean isBlackListed(ItemStack stack, AEKey key) {
        return LegacyCellContents.blocksInsertion(stack, key);
    }
}
