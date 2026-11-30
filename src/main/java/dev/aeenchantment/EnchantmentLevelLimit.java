package dev.aeenchantment;

import java.lang.reflect.Method;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

final class EnchantmentLevelLimit {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ApothicLimit APOTHIC_LIMIT = loadApothicLimit();
    private static boolean warnedAboutApothicLimit;

    private EnchantmentLevelLimit() {
    }

    static int get(Holder<Enchantment> enchantment) {
        if (APOTHIC_LIMIT != null) {
            try {
                return APOTHIC_LIMIT.get(enchantment);
            } catch (ReflectiveOperationException | LinkageError exception) {
                if (!warnedAboutApothicLimit) {
                    warnedAboutApothicLimit = true;
                    LOGGER.warn("Could not read Apothic Enchanting's level limit", exception);
                }
            }
        }
        return enchantment.value().getMaxLevel();
    }

    private static ApothicLimit loadApothicLimit() {
        if (!ModList.get().isLoaded("apothic_enchanting")) {
            return null;
        }
        try {
            // Apothic Enchanting redirects calls in selected vanilla classes, so read its configuration directly.
            var mod = Class.forName("dev.shadowsoffire.apothic_enchanting.ApothicEnchanting");
            var getInfo = mod.getMethod("getEnchInfo", Holder.class);
            return new ApothicLimit(getInfo, getInfo.getReturnType().getMethod("getMaxLevel"));
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.warn("Could not integrate Apothic Enchanting's level limits", exception);
            return null;
        }
    }

    private record ApothicLimit(Method getInfo, Method getMaxLevel) {
        int get(Holder<Enchantment> enchantment) throws ReflectiveOperationException {
            return (int) getMaxLevel.invoke(getInfo.invoke(null, enchantment));
        }
    }
}
