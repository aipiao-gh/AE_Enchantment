package dev.aeenchantment;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class ExperienceReservoirMenu extends AbstractContainerMenu {
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, AEEnchantment.ID);
    static final DeferredHolder<MenuType<?>, MenuType<ExperienceReservoirMenu>> TYPE =
            MENUS.register("experience_reservoir",
                    () -> new MenuType<>((id, inventory) -> new ExperienceReservoirMenu(id, null), FeatureFlags.DEFAULT_FLAGS));
    static final int[] LEVELS = {1, 10, 0}; // Zero is the "all" button.

    private final ExperienceReservoirBlockEntity reservoir;
    private final ContainerLevelAccess access;
    private final DataSlot amount;

    ExperienceReservoirMenu(int id, ExperienceReservoirBlockEntity reservoir) {
        super(TYPE.get(), id);
        this.reservoir = reservoir;
        access = reservoir == null ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(reservoir.getLevel(), reservoir.getBlockPos());
        amount = addDataSlot(reservoir == null ? DataSlot.standalone() : new DataSlot() {
            @Override
            public int get() {
                return reservoir.tank().amount();
            }

            @Override
            public void set(int value) {
            }
        });
    }

    static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    int storedVolume() {
        // Vanilla menu data can travel as a signed short. The tank fits in one unsigned short.
        return amount.get() & 0xFFFF;
    }

    @Override
    public boolean stillValid(Player player) {
        return (reservoir == null || (reservoir.getLevel() == player.level()
                && player.level().getBlockEntity(reservoir.getBlockPos()) == reservoir))
                && stillValid(access, player, ModBlocks.EXPERIENCE_RESERVOIR.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer serverPlayer) || reservoir == null || !stillValid(player)
                || button < 0 || button >= 2 * LEVELS.length) {
            return false;
        }
        int current = PlayerExperience.total(player);
        if (current < 0) {
            return false;
        }
        boolean depositing = button < LEVELS.length;
        int levels = LEVELS[button % LEVELS.length];
        var tank = reservoir.tank();
        int unitsPerPoint = ModFluids.MILLIBUCKETS_PER_XP;
        int available = depositing ? Math.min(current, tank.remainingCapacity() / unitsPerPoint)
                : Math.min(Integer.MAX_VALUE - current, tank.amount() / unitsPerPoint);
        int points = levels == 0 ? available
                : Math.min(available, PlayerExperience.pointsForLevelChange(player, current, depositing ? -levels : levels));
        if (points == 0) {
            return false;
        }
        int playerChange = depositing ? -points : points;
        PlayerExperience.setTotal(serverPlayer, current + playerChange);
        tank.changeAmount(-playerChange * unitsPerPoint);
        return true;
    }
}
