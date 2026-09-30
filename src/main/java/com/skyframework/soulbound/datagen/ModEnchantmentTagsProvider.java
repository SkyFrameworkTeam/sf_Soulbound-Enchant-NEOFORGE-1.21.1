package com.skyframework.soulbound.datagen;

import com.skyframework.soulbound.ModTags;
import com.skyframework.soulbound.SoulboundMod;
import com.skyframework.soulbound.enchantment.ModEnchantments;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EnchantmentTagsProvider;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * How Soulbound is obtained. Mirrors vanilla 1.21.1:
 * <ul>
 *   <li>Non-treasure enchantments reach the table through {@code #minecraft:in_enchanting_table}.</li>
 *   <li>Chest loot AND treasure fishing ({@code gameplay/fishing/treasure} rolls {@code enchant_with_levels}
 *       with {@code options: #minecraft:on_random_loot}) both read {@code #minecraft:on_random_loot}, so no
 *       Global Loot Modifier is needed for fishing.</li>
 *   <li>Librarian books read {@code #minecraft:tradeable}; the experimental "Villager Trade Rebalance" reads
 *       {@code #minecraft:trades/<biome>_common|special} instead.</li>
 * </ul>
 * Deliberately NOT added to {@code #minecraft:non_treasure}: that tag also feeds
 * {@code on_mob_spawn_equipment} and {@code on_traded_equipment}, i.e. mobs spawning with Soulbound gear.
 * Nor to {@code #minecraft:treasure}, so it is not table-excluded and villagers don't double its price.
 */
public final class ModEnchantmentTagsProvider extends EnchantmentTagsProvider {
    public ModEnchantmentTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                                      ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, SoulboundMod.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(ModTags.Enchantments.SOULBOUND_EXCLUSIVE).add(Enchantments.VANISHING_CURSE);

        tag(EnchantmentTags.IN_ENCHANTING_TABLE).add(ModEnchantments.SOULBOUND);
        tag(EnchantmentTags.ON_RANDOM_LOOT).add(ModEnchantments.SOULBOUND);
        tag(EnchantmentTags.TRADEABLE).add(ModEnchantments.SOULBOUND);
        // Trade Rebalance experiment: swamp librarians already trade Vanishing/Mending; Soulbound fits there.
        tag(EnchantmentTags.TRADES_SWAMP_COMMON).add(ModEnchantments.SOULBOUND);
    }
}
