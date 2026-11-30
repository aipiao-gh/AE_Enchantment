package dev.aeenchantment.mixin;

import java.util.Arrays;

import dev.aeenchantment.EnchantingTableRecipe;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentMenu.class)
abstract class EnchantmentMenuMixin {
    @Shadow @Final private Container enchantSlots;
    @Shadow @Final private ContainerLevelAccess access;
    @Shadow @Final private DataSlot enchantmentSeed;
    @Shadow @Final public int[] costs;
    @Shadow @Final public int[] enchantClue;
    @Shadow @Final public int[] levelClue;
    @Shadow public abstract boolean stillValid(Player player);

    @Inject(method = "slotsChanged", at = @At("HEAD"), cancellable = true)
    private void aeenchantment$clearVanillaOffers(Container changed, CallbackInfo callback) {
        if (changed == enchantSlots && EnchantingTableRecipe.find(enchantSlots.getItem(0)) != null) {
            Arrays.fill(costs, 0);
            Arrays.fill(enchantClue, -1);
            Arrays.fill(levelClue, -1);
            callback.cancel();
        }
    }

    @Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
    private void aeenchantment$convertItem(Player player, int button, CallbackInfoReturnable<Boolean> callback) {
        var input = enchantSlots.getItem(0);
        var recipe = EnchantingTableRecipe.find(input);
        if (recipe == null) {
            return;
        }
        var lapis = enchantSlots.getItem(1);
        if (button != EnchantingTableRecipe.BUTTON || !recipe.canApply(player, lapis)) {
            callback.setReturnValue(false);
            return;
        }
        if (player.level().isClientSide()) {
            callback.setReturnValue(true);
            return;
        }
        boolean converted = access.evaluate((level, pos) -> {
            if (!stillValid(player)) {
                return false;
            }
            var result = recipe.result().get();
            int levels = player.hasInfiniteMaterials() ? 0 : EnchantingTableRecipe.LEVEL_COST;
            player.onEnchantmentPerformed(input, levels);
            lapis.consume(1, player);
            enchantmentSeed.set(player.getEnchantmentSeed());
            enchantSlots.setItem(0, result);
            if (lapis.isEmpty()) {
                enchantSlots.setItem(1, ItemStack.EMPTY);
            }
            player.awardStat(Stats.ENCHANT_ITEM);
            if (player instanceof ServerPlayer serverPlayer) {
                CriteriaTriggers.ENCHANTED_ITEM.trigger(serverPlayer, result, levels);
            }
            level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS,
                    1.0F, level.random.nextFloat() * 0.1F + 0.9F);
            return true;
        }, false);
        callback.setReturnValue(converted);
    }
}
