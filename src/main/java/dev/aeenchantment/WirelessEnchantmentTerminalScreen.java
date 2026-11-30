package dev.aeenchantment;

import appeng.client.gui.style.StyleManager;
import de.mari_023.ae2wtlib.api.AE2wtlibAPI;
import de.mari_023.ae2wtlib.api.gui.ScrollingUpgradesPanel;
import de.mari_023.ae2wtlib.api.terminal.IUniversalTerminalCapable;
import de.mari_023.ae2wtlib.api.terminal.WTMenuHost;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

final class WirelessEnchantmentTerminalScreen extends EnchantmentTerminalScreen<WirelessEnchantmentTerminalMenu>
        implements IUniversalTerminalCapable {
    private final ScrollingUpgradesPanel upgradesPanel;

    private WirelessEnchantmentTerminalScreen(WirelessEnchantmentTerminalMenu menu, Inventory inventory,
            Component title) {
        super(menu, inventory, title,
                StyleManager.loadStyleDoc("/screens/terminals/aeenchantment/wireless_enchantment_terminal.json"));
        if (AE2wtlibAPI.isUniversalTerminal(getHost().getItemStack())) {
            addToLeftToolbar(cycleTerminalButton());
        }
        upgradesPanel = addUpgradePanel(widgets, menu);
    }

    static void register(RegisterMenuScreensEvent event) {
        event.register(WirelessEnchantmentTerminalMenu.TYPE, WirelessEnchantmentTerminalScreen::new);
    }

    @Override
    public WTMenuHost getHost() {
        return menu.wirelessHost();
    }

    @Override
    public void storeState() {
        // The shared screen has no pending client-side changes to save when switching.
    }

    @Override
    protected void init() {
        super.init();
        upgradesPanel.setMaxRows(getVisibleRows());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return super.keyPressed(keyCode, scanCode, modifiers) || checkForTerminalKeys(keyCode, scanCode);
    }

    @Override
    public void drawFG(GuiGraphics graphics, int offsetX, int offsetY, int mouseX, int mouseY) {
        var status = menu.getLinkStatus();
        if (status.connected()) {
            super.drawFG(graphics, offsetX, offsetY, mouseX, mouseY);
            return;
        }
        var lines = font.split(status.statusDescription(), imageWidth - 36);
        int center = imageWidth / 2 - 10;
        int y = 20;
        for (var line : lines) {
            graphics.drawString(font, line, center - font.width(line) / 2, y, 0xFF7A2630, false);
            y += font.lineHeight;
        }
    }
}
