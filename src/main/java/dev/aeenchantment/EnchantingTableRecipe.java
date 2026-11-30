package dev.aeenchantment;

import java.util.function.Supplier;

import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEParts;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public record EnchantingTableRecipe(int requiredLevel, Supplier<ItemStack> result) {
    public static final int BUTTON = 0;
    public static final int LEVEL_COST = 1;
    private static final EnchantingTableRecipe TERMINAL = new EnchantingTableRecipe(10, ModItems.TERMINAL::toStack);
    private static final EnchantingTableRecipe ENCHANTER = new EnchantingTableRecipe(20,
            () -> new ItemStack(ModBlocks.ENCHANTER.get()));

    @Nullable
    public static EnchantingTableRecipe find(ItemStack input) {
        if (input.is(AEParts.TERMINAL.asItem())) {
            return TERMINAL;
        }
        if (input.is(AEBlocks.CHARGER.asItem())) {
            return ENCHANTER;
        }
        return null;
    }

    public boolean canApply(Player player, ItemStack lapis) {
        return player.hasInfiniteMaterials() || player.experienceLevel >= requiredLevel && lapis.is(Items.LAPIS_LAZULI);
    }
}
