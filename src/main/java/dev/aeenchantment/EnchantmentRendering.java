package dev.aeenchantment;

import appeng.api.client.AEKeyRenderHandler;
import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.AEItemKey;
import appeng.api.util.AEColor;
import appeng.client.render.tesr.ChargerBlockEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@SuppressWarnings("removal")
@EventBusSubscriber(modid = AEEnchantment.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class EnchantmentRendering implements AEKeyRenderHandler<EnchantmentKey> {
    private static final ResourceLocation EXPERIENCE_STILL = AEEnchantment.id("block/experience_still");
    private static final ResourceLocation EXPERIENCE_FLOWING = AEEnchantment.id("block/experience_flowing");
    private static final int EXPERIENCE_TINT = 0xD9FFFFFF;
    private final AEItemKey icon = AEItemKey.of(Items.ENCHANTED_BOOK);

    @SubscribeEvent
    static void register(FMLClientSetupEvent event) {
        AEKeyRendering.register(EnchantmentKey.TYPE, EnchantmentKey.class, new EnchantmentRendering());
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModFluids.EXPERIENCE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_EXPERIENCE.get(), RenderType.translucent());
        });
        if (ModList.get().isLoaded("neoecoae")) {
            event.enqueueWork(EcoRendering::registerDriveModels);
        }
    }

    @SubscribeEvent
    static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlocks.ENCHANTER_ENTITY.get(), ChargerBlockEntityRenderer.FACTORY);
    }

    @SubscribeEvent
    static void registerFluidTextures(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return EXPERIENCE_STILL;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return EXPERIENCE_FLOWING;
            }

            @Override
            public int getTintColor() {
                return EXPERIENCE_TINT;
            }
        }, ModFluids.EXPERIENCE_TYPE.get());
    }

    @SubscribeEvent
    static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> FastColor.ARGB32.opaque(AEColor.TRANSPARENT.getVariantByTintIndex(tintIndex)),
                ModItems.TERMINAL.get());
        if (ModList.get().isLoaded("neoecoae")) {
            EcoRendering.registerItemColors(event);
        }
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.<EnchantmentTerminalMenu, EnchantmentTerminalScreen<EnchantmentTerminalMenu>>register(
                EnchantmentTerminalMenu.TYPE.get(), EnchantmentTerminalScreen::new);
        event.register(ExperienceReservoirMenu.TYPE.get(), ExperienceReservoirScreen::new);
        if (ModItems.hasWirelessTerminals()) {
            WirelessEnchantmentTerminalScreen.register(event);
        }
    }

    @Override
    public void drawInGui(Minecraft minecraft, GuiGraphics graphics, int x, int y, EnchantmentKey key) {
        AEKeyRendering.drawInGui(minecraft, graphics, x, y, icon);
    }

    @Override
    public void drawOnBlockFace(PoseStack pose, MultiBufferSource buffers, EnchantmentKey key, float scale,
            int light, Level level) {
        AEKeyRendering.drawOnBlockFace(pose, buffers, icon, scale, light, level);
    }

    @Override
    public Component getDisplayName(EnchantmentKey key) {
        var level = Minecraft.getInstance().level;
        if (level != null) {
            var enchantment = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                    .getHolder(key.enchantment());
            if (enchantment.isPresent()) {
                return key.level() == 1 ? enchantment.get().value().description()
                        : Enchantment.getFullname(enchantment.get(), key.level());
            }
        }
        return key.getDisplayName();
    }
}
