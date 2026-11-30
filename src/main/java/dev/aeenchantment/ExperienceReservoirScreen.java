package dev.aeenchantment;

import appeng.client.gui.widgets.AE2Button;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

final class ExperienceReservoirScreen extends AbstractContainerScreen<ExperienceReservoirMenu> {
    private static final ResourceLocation PANEL = ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/background.png");
    private static final String TEXT = "gui.aeenchantment.experience_reservoir.";
    private static final int WIDTH = 212;
    private static final int HEIGHT = 129;
    private static final int[] X_EDGES = {0, 2, WIDTH - 2, WIDTH};
    private static final int[] Y_EDGES = {0, 2, HEIGHT - 2, HEIGHT};
    private static final int[] PANEL_EDGES = {0, 2, 254, 256};
    private static final int INSET = 10;
    private static final int BAR_TOP = 25;
    private static final int BAR_HEIGHT = 15;
    private static final int BAR_TEXT_INSET = 5;
    private static final int DEPOSIT_LABEL_TOP = BAR_TOP + BAR_HEIGHT + 9;
    private static final int TRANSFER_ROW_STEP = 36;
    private static final int TEXT_COLOR = 0xFF3E3D50;
    private static final int BAR_TEXT_COLOR = 0xFF252434;

    ExperienceReservoirScreen(ExperienceReservoirMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        int columns = ExperienceReservoirMenu.LEVELS.length;
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < columns; column++) {
                int buttonId = row * columns + column;
                int levels = ExperienceReservoirMenu.LEVELS[column];
                var label = levels == 0 ? Component.translatable(TEXT + "all")
                        : Component.translatable(TEXT + (levels == 1 ? "level" : "levels"), levels);
                addRenderableWidget(new AE2Button(leftPos + INSET + column * 65,
                        topPos + DEPOSIT_LABEL_TOP + 11 + row * TRANSFER_ROW_STEP,
                        62, 20, label, button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, buttonId)));
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Draw the AE2 panel with its two-pixel edges at native scale.
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                graphics.blit(PANEL, leftPos + X_EDGES[column], topPos + Y_EDGES[row],
                        X_EDGES[column + 1] - X_EDGES[column], Y_EDGES[row + 1] - Y_EDGES[row],
                        (float) PANEL_EDGES[column], (float) PANEL_EDGES[row],
                        PANEL_EDGES[column + 1] - PANEL_EDGES[column], PANEL_EDGES[row + 1] - PANEL_EDGES[row], 256, 256);
            }
        }
        int barLeft = leftPos + INSET;
        int barTop = topPos + BAR_TOP;
        int barBottom = barTop + BAR_HEIGHT;
        int barWidth = imageWidth - 2 * INSET;
        graphics.fill(barLeft, barTop, barLeft + barWidth, barBottom, 0xFF676477);
        graphics.fill(barLeft + 1, barTop + 1, barLeft + barWidth - 1, barBottom - 1, 0xFF9290A4);
        int fillWidth = (int) ((long) (barWidth - 2) * menu.storedVolume() / ExperienceReservoirBlockEntity.CAPACITY);
        if (fillWidth > 0) {
            graphics.fill(barLeft + 1, barTop + 1, barLeft + 1 + fillWidth, barBottom - 1, 0xFF79AC24);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, INSET, INSET, TEXT_COLOR, false);
        var volume = Component.translatable(TEXT + "volume", menu.storedVolume(), ExperienceReservoirBlockEntity.CAPACITY);
        // The digits occupy two fewer pixels than the font's line height.
        int volumeTop = BAR_TOP + (BAR_HEIGHT - font.lineHeight) / 2 + 1;
        graphics.drawString(font, volume, INSET + BAR_TEXT_INSET, volumeTop, BAR_TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable(TEXT + "deposit"), INSET, DEPOSIT_LABEL_TOP, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable(TEXT + "withdraw"), INSET,
                DEPOSIT_LABEL_TOP + TRANSFER_ROW_STEP, TEXT_COLOR, false);
    }
}
