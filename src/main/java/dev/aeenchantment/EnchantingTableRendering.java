package dev.aeenchantment;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = AEEnchantment.ID, value = Dist.CLIENT)
final class EnchantingTableRendering {
    private static final ResourceLocation AVAILABLE = sprite("enchantment_slot");
    private static final ResourceLocation HIGHLIGHTED = sprite("enchantment_slot_highlighted");
    private static final ResourceLocation DISABLED = sprite("enchantment_slot_disabled");

    @SubscribeEvent
    static void renderOffer(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof EnchantmentScreen screen)) {
            return;
        }
        var menu = screen.getMenu();
        var recipe = EnchantingTableRecipe.find(menu.getSlot(0).getItem());
        var client = Minecraft.getInstance();
        if (recipe == null || client.player == null) {
            return;
        }

        var graphics = event.getGuiGraphics();
        var font = client.font;
        int x = screen.getGuiLeft() + 60;
        int y = screen.getGuiTop() + 14;
        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();
        boolean hovered = mouseX >= x && mouseX < x + 108 && mouseY >= y && mouseY < y + 19;
        boolean enabled = recipe.canApply(client.player, menu.getSlot(1).getItem());
        var result = recipe.result().get();
        var row = enabled ? (hovered ? HIGHLIGHTED : AVAILABLE) : DISABLED;
        graphics.blitSprite(row, x, y, 108, 19);
        graphics.renderFakeItem(result, x + 2, y + 1);
        graphics.drawString(font, Component.translatable("gui.aeenchantment.enchanting_table.imbue"), x + 22, y + 6,
                enabled ? (hovered ? 0xFFFF00 : 0x685E4A) : 0x343128, false);
        String minimumLevel = Integer.toString(recipe.requiredLevel());
        graphics.drawString(font, minimumLevel, x + 104 - font.width(minimumLevel), y + 6,
                enabled ? 0x80FF20 : 0xC65E58);

        if (hovered) {
            graphics.renderComponentTooltip(font, List.of(result.getHoverName(),
                    Component.translatable("container.enchant.level.requirement", recipe.requiredLevel())
                            .withStyle(client.player.experienceLevel < recipe.requiredLevel() ? ChatFormatting.RED : ChatFormatting.GRAY),
                    Component.translatable("container.enchant.lapis.one")
                            .withStyle(menu.getGoldCount() == 0 ? ChatFormatting.RED : ChatFormatting.GRAY),
                    Component.translatable("container.enchant.level.one").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        }
    }

    private static ResourceLocation sprite(String name) {
        return ResourceLocation.withDefaultNamespace("container/enchanting_table/" + name);
    }
}
