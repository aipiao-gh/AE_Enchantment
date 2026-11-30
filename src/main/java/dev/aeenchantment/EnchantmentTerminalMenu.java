package dev.aeenchantment;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;

import appeng.api.config.Actionable;
import appeng.api.config.FuzzyMode;
import appeng.api.ids.AEComponents;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.ITerminalHost;
import appeng.helpers.InventoryAction;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.me.common.MEStorageMenu;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

class EnchantmentTerminalMenu extends MEStorageMenu {
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, AEEnchantment.ID);
    private static final String TEXT_PREFIX = "gui.aeenchantment.enchantment_terminal.";
    private static final String DEPOSIT_NETWORK_BOOKS = "depositNetworkBooks";
    private static final int BOOKS_PER_TICK = 32;
    private static final SlotSemantic DEPOSIT_BOOK = SlotSemantics.register("aeenchantment:deposit_book", false);
    private static final SlotSemantic WITHDRAW_BOOK = SlotSemantics.register("aeenchantment:withdraw_book", false);

    static final DeferredHolder<MenuType<?>, MenuType<EnchantmentTerminalMenu>> TYPE =
            MENUS.register("enchantment_terminal", id -> MenuTypeBuilder
                    .create(EnchantmentTerminalMenu::new, EnchantmentTerminalPart.class)
                    .buildUnregistered(id));

    private final SimpleContainer deposit = new SimpleContainer(1);
    private final SimpleContainer withdraw = new SimpleContainer(1);
    private boolean depositPending;
    private NetworkBookDeposit networkDeposit;

    EnchantmentTerminalMenu(MenuType<?> type, int id, Inventory inventory, ITerminalHost host) {
        super(type, id, inventory, host);
        registerClientAction(DEPOSIT_NETWORK_BOOKS, this::startNetworkBookDeposit);
        addSlot(new Slot(deposit, 0, 0, 0) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return getPointRemainder(stack) != null
                        || (stack.is(Items.ENCHANTED_BOOK) && !EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        }, DEPOSIT_BOOK);
        addSlot(new Slot(withdraw, 0, 0, 0) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return canEnchantBook(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        }, WITHDRAW_BOOK);
        deposit.addListener(container -> depositPending = true);
    }

    static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }

    @Override
    public boolean isKeyVisible(AEKey key) {
        return key.getType() == EnchantmentKey.TYPE;
    }

    @Override
    protected boolean hideViewCells() {
        return true;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (depositPending && canUseStorage()) {
            depositPending = false;
            var book = deposit.getItem(0);
            var pointRemainder = getPointRemainder(book);
            if (pointRemainder != null) {
                depositRemainder(pointRemainder);
            } else if (!book.isEmpty()) {
                depositBook(book);
            }
        }
        if (networkDeposit != null) {
            if (canUseStorage()) {
                processNetworkBookDeposit();
            } else {
                networkDeposit = null;
            }
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide()) {
            networkDeposit = null;
            clearContainer(player, deposit);
            clearContainer(player, withdraw);
        }
    }

    private boolean canUseStorage() {
        return !isClientSide() && storage != null && stillValid(getPlayer()) && getHost().getLinkStatus().connected();
    }

    private static GenericStack getPointRemainder(ItemStack stack) {
        var wrapped = stack.get(AEComponents.WRAPPED_STACK);
        return stack.is(Items.ENCHANTED_BOOK) && stack.getCount() == 1
                && EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty()
                && wrapped != null && wrapped.what() instanceof EnchantmentKey key
                && key.level() == 1 && wrapped.amount() > 0 && wrapped.amount() < EnchantmentKey.LEVEL_ONE_POINTS
                ? wrapped : null;
    }

    private static ItemStack pointRemainderBook(AEKey key, long points) {
        var book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(AEComponents.WRAPPED_STACK, new GenericStack(key, points));
        book.set(DataComponents.ITEM_NAME, Component.translatable(TEXT_PREFIX + "point_remainder", key.getDisplayName(), points));
        return book;
    }

    private static boolean canEnchantBook(ItemStack stack) {
        return (stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK)) && !stack.has(AEComponents.WRAPPED_STACK);
    }

    private void depositRemainder(GenericStack points) {
        long inserted = storage.insert(points.what(), points.amount(), Actionable.MODULATE, getActionSource());
        if (inserted > 0) {
            long remaining = points.amount() - inserted;
            deposit.setItem(0, remaining == 0 ? ItemStack.EMPTY : pointRemainderBook(points.what(), remaining));
            depositPending = false;
        }
        if (inserted < points.amount()) {
            showMessage("deposit_full");
        }
    }

    private void depositBook(ItemStack book) {
        var points = getBookPoints(book);
        if (points.isEmpty()) {
            showMessage("deposit_invalid");
            return;
        }
        var result = canDeposit(points) ? insertBookPoints(points) : BookDepositResult.UNCHANGED;
        if (result != BookDepositResult.UNCHANGED) {
            deposit.setItem(0, ItemStack.EMPTY);
        }
        if (result == BookDepositResult.UNCHANGED) {
            showMessage("deposit_full");
        } else if (result == BookDepositResult.PARTIAL) {
            showMessage("transfer_partial");
        }
    }

    private static Map<Holder<Enchantment>, Long> getBookPoints(ItemStack book) {
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(book);
        if (!book.is(Items.ENCHANTED_BOOK) || book.getCount() != 1 || enchantments.isEmpty()) {
            return Map.of();
        }
        var points = new LinkedHashMap<Holder<Enchantment>, Long>();
        for (var entry : enchantments.entrySet()) {
            int level = entry.getIntValue();
            if (entry.getKey().unwrapKey().isEmpty() || level < 1 || level > EnchantmentKey.MAX_UNIT_LEVEL) {
                return Map.of();
            }
            points.put(entry.getKey(), EnchantmentKey.unitsForLevel(level));
        }
        return points;
    }

    private boolean canDeposit(Map<Holder<Enchantment>, Long> points) {
        var source = getActionSource();
        for (var entry : points.entrySet()) {
            var key = new EnchantmentKey(entry.getKey().unwrapKey().orElseThrow());
            long amount = entry.getValue();
            if (storage.insert(key, amount, Actionable.SIMULATE, source) != amount) {
                return false;
            }
        }
        return true;
    }

    private BookDepositResult insertBookPoints(Map<Holder<Enchantment>, Long> points) {
        var source = getActionSource();
        var inserted = new LinkedHashMap<Holder<Enchantment>, Long>();
        for (var entry : points.entrySet()) {
            var enchantment = entry.getKey();
            long amount = entry.getValue();
            long accepted = storage.insert(new EnchantmentKey(enchantment.unwrapKey().orElseThrow()),
                    amount, Actionable.MODULATE, source);
            inserted.put(enchantment, accepted);
            if (accepted != amount) {
                return undoDeposit(points, inserted);
            }
        }
        return BookDepositResult.CONVERTED;
    }

    private BookDepositResult undoDeposit(Map<Holder<Enchantment>, Long> points, Map<Holder<Enchantment>, Long> inserted) {
        var unrecovered = new LinkedHashMap<Holder<Enchantment>, Long>();
        for (var entry : inserted.entrySet()) {
            long accepted = entry.getValue();
            if (accepted == 0) {
                continue;
            }
            var enchantment = entry.getKey();
            var key = new EnchantmentKey(enchantment.unwrapKey().orElseThrow());
            long remaining = accepted - storage.extract(key, accepted, Actionable.MODULATE, getActionSource());
            if (remaining > 0) {
                unrecovered.put(enchantment, remaining);
            }
        }
        if (unrecovered.isEmpty()) {
            return BookDepositResult.UNCHANGED;
        }
        // A storage provider can accept insertion while refusing extraction. Refund only the uncredited points.
        points.forEach((enchantment, amount) -> refundPoints(enchantment, amount - unrecovered.getOrDefault(enchantment, 0L)));
        return BookDepositResult.PARTIAL;
    }

    void depositNetworkBooks() {
        sendClientAction(DEPOSIT_NETWORK_BOOKS);
    }

    private void startNetworkBookDeposit() {
        if (!canUseStorage() || networkDeposit != null) {
            return;
        }
        var books = new ArrayDeque<NetworkBook>();
        var available = storage.getAvailableStacks().findFuzzy(AEItemKey.of(Items.ENCHANTED_BOOK), FuzzyMode.IGNORE_ALL);
        for (var entry : available) {
            if (entry.getLongValue() > 0 && entry.getKey() instanceof AEItemKey item
                    && item.is(Items.ENCHANTED_BOOK) && item.get(AEComponents.WRAPPED_STACK) == null) {
                books.addLast(new NetworkBook(item, entry.getLongValue()));
            }
        }
        if (books.isEmpty()) {
            showMessage("network_deposit_empty");
        } else {
            networkDeposit = new NetworkBookDeposit(books);
        }
    }

    private void processNetworkBookDeposit() {
        var task = networkDeposit;
        var source = getActionSource();
        for (int i = 0; i < BOOKS_PER_TICK && !task.books.isEmpty(); i++) {
            var book = task.books.getFirst();
            if (book.points.isEmpty() || !canDeposit(book.points)
                    || storage.extract(book.key, 1, Actionable.MODULATE, source) != 1) {
                task.skipped = true;
                task.books.removeFirst();
                continue;
            }

            var result = insertBookPoints(book.points);
            if (result == BookDepositResult.CONVERTED) {
                task.converted++;
                if (--book.remaining == 0) {
                    task.books.removeFirst();
                }
                continue;
            }

            task.skipped = true;
            task.books.removeFirst();
            if (result == BookDepositResult.PARTIAL) {
                task.refunded = true;
            } else if (storage.insert(book.key, 1, Actionable.MODULATE, source) != 1) {
                // Extraction-only storage cannot take the original book back.
                getPlayerInventory().placeItemBackInInventory(book.key.toStack());
                task.refunded = true;
            }
        }
        if (!task.books.isEmpty()) {
            return;
        }
        networkDeposit = null;
        if (task.refunded) {
            showMessage("network_deposit_refunded", task.converted);
        } else if (task.skipped) {
            showMessage("network_deposit_skipped", task.converted);
        } else {
            showMessage("network_deposit_done", task.converted);
        }
    }

    private enum BookDepositResult {
        CONVERTED, UNCHANGED, PARTIAL
    }

    private static final class NetworkBook {
        private final AEItemKey key;
        private final Map<Holder<Enchantment>, Long> points;
        private long remaining;

        NetworkBook(AEItemKey key, long remaining) {
            this.key = key;
            this.points = getBookPoints(key.toStack());
            this.remaining = remaining;
        }
    }

    private static final class NetworkBookDeposit {
        private final ArrayDeque<NetworkBook> books;
        private long converted;
        private boolean skipped;
        private boolean refunded;

        NetworkBookDeposit(ArrayDeque<NetworkBook> books) {
            this.books = books;
        }
    }

    @Override
    protected void handleNetworkInteraction(ServerPlayer player, AEKey key, InventoryAction action) {
        if (action != InventoryAction.PICKUP_OR_SET_DOWN || !(key instanceof EnchantmentKey enchantmentKey)
                || enchantmentKey.level() != 1 || !getCarried().isEmpty() || !canUseStorage()) {
            return;
        }
        var enchantment = registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolder(enchantmentKey.enchantment()).orElse(null);
        if (enchantment == null) {
            return;
        }
        var book = withdraw.getItem(0);
        if (book.getCount() != 1 || !canEnchantBook(book)) {
            showMessage("withdraw_needs_book");
            return;
        }
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(book);
        int level = enchantments.getLevel(enchantment);
        int maxLevel = Math.min(EnchantmentKey.MAX_UNIT_LEVEL, EnchantmentLevelLimit.get(enchantment));
        if (level >= maxLevel) {
            showMessage("withdraw_max_level", maxLevel);
            return;
        }

        int nextLevel = level + 1;
        long points = EnchantmentKey.unitsForLevel(nextLevel)
                - (level == 0 ? 0 : EnchantmentKey.unitsForLevel(level));
        var source = getActionSource();
        if (storage.extract(key, points, Actionable.SIMULATE, source) != points) {
            showMessage("withdraw_insufficient", points);
            return;
        }

        var upgraded = book.transmuteCopy(Items.ENCHANTED_BOOK);
        var edited = new ItemEnchantments.Mutable(enchantments);
        edited.set(enchantment, nextLevel);
        EnchantmentHelper.setEnchantments(upgraded, edited.toImmutable());
        long extracted = storage.extract(key, points, Actionable.MODULATE, source);
        if (extracted == points) {
            withdraw.setItem(0, upgraded);
        } else {
            long remainder = extracted == 0 ? 0 : extracted - storage.insert(key, extracted, Actionable.MODULATE, source);
            if (remainder > 0) {
                refundPoints(enchantment, remainder);
                showMessage("transfer_partial");
            } else {
                showMessage("withdraw_insufficient", points);
            }
        }
    }

    private void refundPoints(Holder<Enchantment> enchantment, long points) {
        while (points >= EnchantmentKey.LEVEL_ONE_POINTS) {
            long levelOneCopies = points / EnchantmentKey.LEVEL_ONE_POINTS;
            int level = Long.SIZE - Long.numberOfLeadingZeros(levelOneCopies);
            var book = new ItemStack(Items.ENCHANTED_BOOK);
            var enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            enchantments.set(enchantment, level);
            EnchantmentHelper.setEnchantments(book, enchantments.toImmutable());
            getPlayerInventory().placeItemBackInInventory(book);
            points -= EnchantmentKey.unitsForLevel(level);
        }
        if (points > 0) {
            // Carry the exact remainder when the points cannot make a level-one book.
            var key = new EnchantmentKey(enchantment.unwrapKey().orElseThrow());
            getPlayerInventory().placeItemBackInInventory(pointRemainderBook(key, points));
        }
    }

    private void showMessage(String message, Object... arguments) {
        getPlayer().displayClientMessage(Component.translatable(TEXT_PREFIX + message, arguments), true);
    }
}
