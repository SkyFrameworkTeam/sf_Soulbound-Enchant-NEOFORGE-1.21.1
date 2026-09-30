package com.skyframework.soulbound;

import com.mojang.logging.LogUtils;
import com.skyframework.soulbound.datagen.ModDataGenerators;
import com.skyframework.soulbound.event.SoulboundDeathHandler;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(SoulboundMod.MOD_ID)
public final class SoulboundMod {
    public static final String MOD_ID = "soulbound_sf";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SoulboundMod(IEventBus modBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, SoulboundConfig.SPEC);

        modBus.addListener(ModDataGenerators::gatherData);
        NeoForge.EVENT_BUS.register(SoulboundDeathHandler.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
