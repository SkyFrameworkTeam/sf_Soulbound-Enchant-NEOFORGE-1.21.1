package com.skyframework.soulbound.datagen;

import com.skyframework.soulbound.SoulboundMod;
import com.skyframework.soulbound.enchantment.ModEnchantments;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class ModDataGenerators {
    private static final RegistrySetBuilder DATAPACK_ENTRIES = new RegistrySetBuilder()
            .add(Registries.ENCHANTMENT, ModEnchantments::bootstrap);

    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper existingFiles = event.getExistingFileHelper();

        // Writes data/soulbound_sf/enchantment/soulbound.json.
        DatapackBuiltinEntriesProvider datapackEntries = generator.addProvider(
                event.includeServer(),
                new DatapackBuiltinEntriesProvider(output, event.getLookupProvider(), DATAPACK_ENTRIES, Set.of(SoulboundMod.MOD_ID)));
        // Lookup that also contains soulbound_sf:soulbound, so the enchantment tags can reference it.
        CompletableFuture<HolderLookup.Provider> lookupWithEntries = datapackEntries.getRegistryProvider();

        generator.addProvider(event.includeServer(),
                new ModEnchantmentTagsProvider(output, lookupWithEntries, existingFiles));
        generator.addProvider(event.includeServer(),
                new ModItemTagsProvider(output, event.getLookupProvider(),
                        CompletableFuture.completedFuture(TagsProvider.TagLookup.empty()), existingFiles));
    }

    private ModDataGenerators() {
    }
}
