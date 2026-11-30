package dev.aeenchantment;

import java.util.List;
import java.util.Objects;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

public final class EnchantmentKey extends AEKey {
    private static final int MAX_LEVEL = 255;
    private static final int LEVEL_ONE_POINT_SHIFT = 5;
    static final long LEVEL_ONE_POINTS = 1L << LEVEL_ONE_POINT_SHIFT;
    static final int MAX_UNIT_LEVEL = Long.SIZE - 1 - LEVEL_ONE_POINT_SHIFT;
    private static final MapCodec<EnchantmentKey> KEY_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceKey.codec(Registries.ENCHANTMENT).fieldOf("id").forGetter(key -> key.enchantment),
            Codec.intRange(1, MAX_LEVEL).fieldOf("level").forGetter(key -> key.level)
    ).apply(instance, EnchantmentKey::new));

    public static final AEKeyType TYPE = new AEKeyType(AEEnchantment.id("enchantment"), EnchantmentKey.class,
            Component.translatable("keytype.aeenchantment.enchantment")) {
        @Override
        public MapCodec<EnchantmentKey> codec() {
            return KEY_CODEC;
        }

        @Override
        public int getAmountPerByte() {
            return StorageTiers.POINTS_PER_BYTE;
        }

        @Override
        public EnchantmentKey readFromPacket(RegistryFriendlyByteBuf input) {
            var id = input.readResourceLocation();
            return new EnchantmentKey(ResourceKey.create(Registries.ENCHANTMENT, id), input.readVarInt());
        }
    };

    private final ResourceKey<Enchantment> enchantment;
    private final int level;

    public EnchantmentKey(ResourceKey<Enchantment> enchantment) {
        this(enchantment, 1);
    }

    // Levels above one are retained in the codecs for older cells and saved filters.
    private EnchantmentKey(ResourceKey<Enchantment> enchantment, int level) {
        if (level < 1 || level > MAX_LEVEL) {
            throw new IllegalArgumentException("Enchantment level must be between 1 and " + MAX_LEVEL);
        }
        this.enchantment = Objects.requireNonNull(enchantment);
        this.level = level;
    }

    public static long unitsForLevel(int level) {
        if (level < 1 || level > MAX_UNIT_LEVEL) {
            throw new IllegalArgumentException("Storage units require an enchantment level between 1 and " + MAX_UNIT_LEVEL);
        }
        return LEVEL_ONE_POINTS << (level - 1);
    }

    /**
     * Converts copies of an enchantment at one level into the storage points held by AE2.
     */
    public static GenericStack forStorage(ResourceKey<Enchantment> enchantment, int level, long copies) {
        if (copies < 1) {
            throw new IllegalArgumentException("At least one enchantment copy is required");
        }
        return new GenericStack(new EnchantmentKey(enchantment), Math.multiplyExact(copies, unitsForLevel(level)));
    }

    public ResourceKey<Enchantment> enchantment() {
        return enchantment;
    }

    public int level() {
        return level;
    }

    @Override
    public AEKeyType getType() {
        return TYPE;
    }

    @Override
    public EnchantmentKey dropSecondary() {
        return level == 1 ? this : new EnchantmentKey(enchantment);
    }

    @Override
    public ResourceKey<Enchantment> getPrimaryKey() {
        return enchantment;
    }

    @Override
    public ResourceLocation getId() {
        return enchantment.location();
    }

    @Override
    public CompoundTag toTag(HolderLookup.Provider registries) {
        return (CompoundTag) KEY_CODEC.codec().encodeStart(NbtOps.INSTANCE, this).getOrThrow();
    }

    @Override
    public void writeToPacket(RegistryFriendlyByteBuf data) {
        data.writeResourceLocation(getId());
        data.writeVarInt(level);
    }

    @Override
    protected Component computeDisplayName() {
        String translationKey = getId().toLanguageKey("enchantment");
        var name = Component.translatableWithFallback(translationKey, getId().toString());
        if (level != 1) {
            name.append(" ")
                    .append(Component.translatableWithFallback("enchantment.level." + level, Integer.toString(level)));
        }
        return name;
    }

    @Override
    public void addDrops(long amount, List<ItemStack> drops, Level level, BlockPos pos) {
        // Stored enchantments have no physical item form.
    }

    @Override
    public boolean hasComponents() {
        return level != 1;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof EnchantmentKey key && enchantment == key.enchantment && level == key.level;
    }

    @Override
    public int hashCode() {
        return 31 * enchantment.hashCode() + level;
    }
}
