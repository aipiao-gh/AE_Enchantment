package dev.aeenchantment;

import java.util.ArrayList;
import java.util.Optional;
import java.util.Set;

import appeng.api.client.AEKeyRendering;
import appeng.api.config.ActionItems;
import appeng.api.config.Settings;
import appeng.api.config.SortDir;
import appeng.api.config.SortOrder;
import appeng.api.config.TerminalStyle;
import appeng.api.config.ViewItems;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.AmountFormat;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.me.common.Repo;
import appeng.client.gui.style.Blitter;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.ActionButton;
import appeng.client.gui.widgets.ISortSource;
import appeng.client.gui.widgets.Scrollbar;
import appeng.client.gui.widgets.SettingToggleButton;
import appeng.core.network.bidirectional.ConfigValuePacket;
import appeng.helpers.InventoryAction;
import appeng.util.Platform;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

class EnchantmentTerminalScreen<M extends EnchantmentTerminalMenu> extends AEBaseScreen<M> implements ISortSource {
    private static final ResourceLocation ROW_TEXTURE = AEEnchantment.id(
            "textures/guis/enchantment_terminal_row.png");
    private static final int LIST_X = 9;
    private static final int LIST_Y = 19;
    private static final int ROW_WIDTH = 158;
    private static final int ROW_HEIGHT = 15;
    private static final int ROW_SPACING = 16;
    private static final int MIN_ROWS = 2;
    private static final int NAME_COLOR = 0xFF414054;
    private static final int AMOUNT_COLOR = 0xFF4E5877;
    private static final int TEXT_PADDING = 4;
    private static final String ELLIPSIS = "…";

    private final Scrollbar scrollbar;
    private final Repo repo;
    private final SettingToggleButton<SortOrder> sortByButton;
    private final SettingToggleButton<SortDir> sortDirectionButton;
    private final Blitter header = style.getImage("header").copy();
    private final Blitter listBackground = style.getImage("list").copy();
    private final Blitter footer = style.getImage("footer").copy();
    private final Blitter scrollbarTop = style.getImage("scrollbarTop").copy();
    private final Blitter scrollbarTrack = style.getImage("scrollbarTrack").copy();
    private final Blitter scrollbarBottom = style.getImage("scrollbarBottom").copy();
    private int rows = MIN_ROWS;

    EnchantmentTerminalScreen(M menu, Inventory inventory, Component title) {
        this(menu, inventory, title,
                StyleManager.loadStyleDoc("/screens/terminals/aeenchantment/enchantment_terminal.json"));
    }

    EnchantmentTerminalScreen(M menu, Inventory inventory, Component title, ScreenStyle style) {
        super(menu, inventory, title, style);
        scrollbar = widgets.addScrollBar("scrollbar", Scrollbar.BIG);
        repo = new Repo(scrollbar, this);
        repo.setRowSize(1);
        repo.setUpdateViewListener(this::updateScrollbar);
        menu.setClientRepo(repo);
        updateScrollbar();

        sortByButton = addToLeftToolbar(new SettingToggleButton<>(
                Settings.SORT_BY, getSortBy(), Platform::isSortOrderAvailable, this::toggleSortSetting));
        sortDirectionButton = addToLeftToolbar(new SettingToggleButton<>(
                Settings.SORT_DIRECTION, getSortDir(), this::toggleSortSetting));
        addToLeftToolbar(new SettingToggleButton<>(
                Settings.TERMINAL_STYLE, config.getTerminalStyle(), this::toggleTerminalStyle));
        var depositNetworkBooks = new ActionButton(ActionItems.STASH, menu::depositNetworkBooks);
        depositNetworkBooks.setMessage(Component.translatable("gui.aeenchantment.enchantment_terminal.network_deposit_button"));
        addToLeftToolbar(depositNetworkBooks);
        menu.setGui(this::updateSortSettings);

        var search = widgets.addTextField("search");
        search.setTextColor(0x414054);
        search.setPlaceholder(Component.translatable("gui.aeenchantment.enchantment_terminal.search"));
        search.setResponder(text -> {
            repo.setSearchString(text);
            repo.updateView();
        });
    }

    private void updateScrollbar() {
        scrollbar.setHeight(rows * ROW_SPACING - 2);
        scrollbar.setRange(0, Math.max(0, repo.size() - rows), Math.max(1, rows / 6));
    }

    int getVisibleRows() {
        return rows;
    }

    @Override
    protected void init() {
        int fixedHeight = header.getSrcHeight() + footer.getSrcHeight();
        int availableHeight = height - 2 * config.getTerminalMargin();
        int possibleRows = Math.max(MIN_ROWS, (availableHeight - fixedHeight) / ROW_SPACING);
        rows = Math.max(MIN_ROWS, config.getTerminalStyle().getRows(possibleRows));
        imageWidth = header.getSrcWidth();
        imageHeight = fixedHeight + rows * ROW_SPACING;
        super.init();
        updateScrollbar();
    }

    private <T extends Enum<T>> void toggleSortSetting(SettingToggleButton<T> button, boolean backwards) {
        T next = button.getNextValue(backwards);
        PacketDistributor.sendToServer(new ConfigValuePacket(button.getSetting(), next));
        button.set(next);
    }

    private void updateSortSettings() {
        sortByButton.set(getSortBy());
        sortDirectionButton.set(getSortDir());
        repo.updateView();
    }

    private void toggleTerminalStyle(SettingToggleButton<TerminalStyle> button, boolean backwards) {
        TerminalStyle next = button.getNextValue(backwards);
        config.setTerminalStyle(next);
        button.set(next);
        rebuildWidgets();
    }

    @Override
    public void drawBG(GuiGraphics graphics, int offsetX, int offsetY, int mouseX, int mouseY, float partialTicks) {
        int listTop = offsetY + header.getSrcHeight();
        int listHeight = rows * ROW_SPACING;
        header.dest(offsetX, offsetY).blit(graphics);
        listBackground.dest(offsetX, listTop, imageWidth, listHeight).blit(graphics);
        footer.dest(offsetX, listTop + listHeight).blit(graphics);

        var scrollbarBounds = scrollbar.getBounds();
        int trackX = offsetX + scrollbarBounds.getX() + (scrollbarBounds.getWidth() - scrollbarTop.getSrcWidth()) / 2;
        int trackY = offsetY + scrollbarBounds.getY() - 1;
        int trackTopHeight = scrollbarTop.getSrcHeight();
        scrollbarTop.dest(trackX, trackY).blit(graphics);
        scrollbarTrack.dest(trackX, trackY + trackTopHeight, scrollbarTrack.getSrcWidth(),
                listHeight - trackTopHeight - scrollbarBottom.getSrcHeight()).blit(graphics);
        scrollbarBottom.dest(trackX, trackY + listHeight - scrollbarBottom.getSrcHeight()).blit(graphics);
    }

    @Override
    public void drawFG(GuiGraphics graphics, int offsetX, int offsetY, int mouseX, int mouseY) {
        if (!menu.getLinkStatus().connected()) {
            return;
        }
        int hoveredRow = rowAt(mouseX - offsetX, mouseY - offsetY);
        for (int row = 0; row < rows; row++) {
            var entry = repo.get(row);
            if (entry == null) {
                break;
            }
            int y = LIST_Y + row * ROW_SPACING;
            int textureY = row == hoveredRow ? ROW_HEIGHT : 0;
            graphics.blit(ROW_TEXTURE, LIST_X, y, 0, textureY, ROW_WIDTH, ROW_HEIGHT, ROW_WIDTH, 2 * ROW_HEIGHT);
            var key = entry.getWhat();
            var amount = key.formatAmount(entry.getStoredAmount(), AmountFormat.SLOT);
            int amountX = LIST_X + ROW_WIDTH - TEXT_PADDING - font.width(amount);
            int nameX = LIST_X + TEXT_PADDING;
            int availableNameWidth = amountX - nameX - TEXT_PADDING;
            int textY = y + (ROW_HEIGHT - font.lineHeight) / 2;

            FormattedText name = AEKeyRendering.getDisplayName(key);
            if (font.width(name) > availableNameWidth) {
                name = FormattedText.composite(
                        font.substrByWidth(name, availableNameWidth - font.width(ELLIPSIS)),
                        FormattedText.of(ELLIPSIS));
            }
            graphics.drawString(font, Language.getInstance().getVisualOrder(name), nameX, textY, NAME_COLOR, false);
            graphics.drawString(font, amount, amountX, textY, AMOUNT_COLOR, false);
        }
    }

    private int rowAt(int x, int y) {
        int relativeY = y - LIST_Y;
        if (x < LIST_X || x >= LIST_X + ROW_WIDTH || relativeY < 0 || relativeY >= rows * ROW_SPACING
                || relativeY % ROW_SPACING >= ROW_HEIGHT) {
            return -1;
        }
        return relativeY / ROW_SPACING;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = rowAt((int) Math.floor(mouseX - leftPos), (int) Math.floor(mouseY - topPos));
        if (button == 0 && row >= 0 && menu.getLinkStatus().connected() && menu.getCarried().isEmpty()) {
            var entry = repo.get(row);
            if (entry != null) {
                menu.handleInteraction(entry.getSerial(), InventoryAction.PICKUP_OR_SET_DOWN);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        int row = rowAt(mouseX - leftPos, mouseY - topPos);
        if (row >= 0 && menu.getCarried().isEmpty() && menu.getLinkStatus().connected()) {
            var entry = repo.get(row);
            if (entry != null) {
                var key = entry.getWhat();
                var tooltip = new ArrayList<>(AEKeyRendering.getTooltip(key));
                tooltip.add(Component.translatable("gui.aeenchantment.enchantment_terminal.stored_units",
                        key.formatAmount(entry.getStoredAmount(), AmountFormat.FULL)));
                graphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
                return;
            }
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public SortOrder getSortBy() {
        return menu.getConfigManager().getSetting(Settings.SORT_BY);
    }

    @Override
    public SortDir getSortDir() {
        return menu.getConfigManager().getSetting(Settings.SORT_DIRECTION);
    }

    @Override
    public ViewItems getSortDisplay() {
        return ViewItems.STORED;
    }

    @Override
    public Set<AEKeyType> getSortKeyTypes() {
        return Set.of(EnchantmentKey.TYPE);
    }
}
