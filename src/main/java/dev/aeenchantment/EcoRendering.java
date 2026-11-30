package dev.aeenchantment;

import java.util.List;

import cn.dancingsnow.neoecoae.api.ECOCellModels;
import cn.dancingsnow.neoecoae.client.NEItemColors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

final class EcoRendering {
    private static final List<StorageTiers.MatrixTier> TIERS =
            List.of(StorageTiers.LE4, StorageTiers.LE6, StorageTiers.LE9);

    private EcoRendering() {
    }

    static void registerDriveModels() {
        for (var tier : TIERS) {
            ECOCellModels.register(matrixItem(tier), AEEnchantment.id("block/cell/storage_cell_" + tier.name()));
        }
    }

    static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(NEItemColors::getCellColor, TIERS.stream().map(EcoRendering::matrixItem).toArray(Item[]::new));
    }

    private static Item matrixItem(StorageTiers.MatrixTier tier) {
        return BuiltInRegistries.ITEM.getOptional(AEEnchantment.id(EcoItems.matrixItemName(tier))).orElseThrow();
    }
}
