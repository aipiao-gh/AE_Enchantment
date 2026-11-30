package dev.aeenchantment;

import java.util.function.Supplier;

import appeng.api.stacks.AEKey;
import cn.dancingsnow.neoecoae.all.NERegistries;
import cn.dancingsnow.neoecoae.api.ECOTier;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.items.ECOStorageCellItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class EcoItems {
    private EcoItems() {
    }

    static String matrixItemName(StorageTiers.MatrixTier tier) {
        return "eco_enchantment_storage_cell_" + tier.name();
    }

    static void register(IEventBus modBus, DeferredRegister.Items items) {
        var cellTypes = DeferredRegister.create(NERegistries.Keys.CELL_TYPE, AEEnchantment.ID);
        var enchantmentType = cellTypes.register("enchantment",
                () -> new ECOCellType(EnchantmentKey.TYPE.getDescription(), StorageTiers.ECO_CELL_TYPES));
        cellTypes.register(modBus);

        registerMatrix(items, StorageTiers.LE4, ECOTier.L4, enchantmentType);
        registerMatrix(items, StorageTiers.LE6, ECOTier.L6, enchantmentType);
        registerMatrix(items, StorageTiers.LE9, ECOTier.L9, enchantmentType);
        items.registerSimpleItem("eco_enchantment_matrix_housing");
    }

    private static void registerMatrix(DeferredRegister.Items items, StorageTiers.MatrixTier tier, ECOTier ecoTier,
            Supplier<ECOCellType> cellType) {
        items.registerItem(matrixItemName(tier),
                properties -> new ECOStorageCellItem(properties.stacksTo(1), ecoTier, EnchantmentKey.TYPE,
                        cellType, tier.bytes(), tier.bytesPerType(), tier.idleDrain()) {
                    @Override
                    public void verifyComponentsAfterLoad(ItemStack stack) {
                        super.verifyComponentsAfterLoad(stack);
                        LegacyCellContents.migrate(stack, getBytes(), getBytesPerType());
                    }

                    @Override
                    public boolean isBlackListed(ItemStack stack, AEKey key) {
                        return LegacyCellContents.blocksInsertion(stack, key);
                    }
                });
    }
}
