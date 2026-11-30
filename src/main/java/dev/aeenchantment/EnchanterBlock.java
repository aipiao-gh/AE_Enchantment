package dev.aeenchantment;

import appeng.api.orientation.IOrientationStrategy;
import appeng.api.orientation.OrientationStrategies;
import appeng.block.AEBaseEntityBlock;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidUtil;

final class EnchanterBlock extends AEBaseEntityBlock<EnchanterBlockEntity> {
    private static final int XP_PER_MANUAL_DEPOSIT = 10;
    private static final ResourceLocation EXPERIENCE_NUGGET = ResourceLocation.fromNamespaceAndPath("create", "experience_nugget");
    private static final String TEXT_PREFIX = "block.aeenchantment.enchanter.";

    EnchanterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    public IOrientationStrategy getOrientationStrategy() {
        return OrientationStrategies.horizontalFacing();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING,
                rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        var charger = AEBlocks.CHARGER.block();
        var chargerState = charger.getOrientationStrategy().setFacing(charger.defaultBlockState(),
                state.getValue(BlockStateProperties.HORIZONTAL_FACING));
        return charger.getShape(chargerState, level, pos, context);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof EnchanterBlockEntity enchanter)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean crystal = EnchanterBlockEntity.isInput(stack);
        boolean nugget = EXPERIENCE_NUGGET.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        if (!crystal && !nugget && stack.getCapability(Capabilities.FluidHandler.ITEM) == null) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level.isClientSide()) {
            return ItemInteractionResult.SUCCESS;
        }
        if (crystal) {
            var inventory = enchanter.getInternalInventory();
            if (inventory.getStackInSlot(0).isEmpty()) {
                inventory.setItemDirect(0, stack.copyWithCount(1));
                stack.consume(1, player);
                if (!enchanter.hasExperienceForCrystal()) {
                    show(player, "needs_experience", EnchanterBlockEntity.XP_PER_CRYSTAL);
                }
            }
        } else if (nugget) {
            int volume = 3 * ModFluids.MILLIBUCKETS_PER_XP;
            if (enchanter.remainingCapacity() >= volume) {
                enchanter.addExperience(volume);
                stack.consume(1, player);
            } else {
                show(player, "tank_full");
            }
        } else if (!FluidUtil.interactWithFluidHandler(player, hand, enchanter.tank())) {
            showTank(player, enchanter);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof EnchanterBlockEntity enchanter) || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isShiftKeyDown()) {
                // Two full levels contain 16 XP, enough for a manual deposit.
                int available = player.experienceLevel >= 2 ? XP_PER_MANUAL_DEPOSIT
                        : 7 * player.experienceLevel + Math.round(player.experienceProgress * player.getXpNeededForNextLevel());
                int freeXp = enchanter.remainingCapacity() / ModFluids.MILLIBUCKETS_PER_XP;
                int points = Math.min(XP_PER_MANUAL_DEPOSIT, Math.min(available, freeXp));
                if (points > 0) {
                    player.giveExperiencePoints(-points);
                    enchanter.addExperience(points * ModFluids.MILLIBUCKETS_PER_XP);
                }
                showTank(player, enchanter);
            } else {
                var inventory = enchanter.getInternalInventory();
                var stored = inventory.getStackInSlot(0);
                if (!stored.isEmpty()) {
                    inventory.setItemDirect(0, ItemStack.EMPTY);
                    player.setItemInHand(InteractionHand.MAIN_HAND, stored);
                } else {
                    showTank(player, enchanter);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static void showTank(Player player, EnchanterBlockEntity enchanter) {
        var tank = enchanter.tank();
        show(player, "tank", tank.getFluidInTank(0).getAmount(), tank.getTankCapacity(0));
    }

    private static void show(Player player, String message, Object... arguments) {
        player.displayClientMessage(Component.translatable(TEXT_PREFIX + message, arguments), true);
    }
}
