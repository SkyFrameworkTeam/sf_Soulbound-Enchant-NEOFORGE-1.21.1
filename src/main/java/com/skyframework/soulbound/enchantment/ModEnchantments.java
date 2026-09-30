package com.skyframework.soulbound.enchantment;

import com.skyframework.soulbound.ModTags;
import com.skyframework.soulbound.SoulboundMod;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

/**
 * Soulbound is data-driven: its JSON (data/soulbound_sf/enchantment/soulbound.json) is produced by
 * {@link #bootstrap} during {@code runData}. It has no effect components; the keep-on-death behaviour
 * lives in {@link com.skyframework.soulbound.event.SoulboundDeathHandler}.
 */
public final class ModEnchantments {
    public static final ResourceKey<Enchantment> SOULBOUND =
            ResourceKey.create(Registries.ENCHANTMENT, SoulboundMod.id("soulbound"));

    // Vanilla rarity convention for enchantments: common = weight 10 / anvil 1, uncommon = 5 / 2,
    // rare = 2 / 4, very rare = 1 / 8. Soulbound is "uncommon".
    private static final int WEIGHT = 5;
    private static final int ANVIL_COST = 2;

    public static void bootstrap(BootstrapContext<Enchantment> context) {
        HolderGetter<Item> items = context.lookup(Registries.ITEM);
        HolderGetter<Enchantment> enchantments = context.lookup(Registries.ENCHANTMENT);

        context.register(
                SOULBOUND,
                Enchantment.enchantment(
                                Enchantment.definition(
                                        items.getOrThrow(ModTags.Items.SOULBOUND_ENCHANTABLE),
                                        WEIGHT,
                                        1,
                                        // Level 1 only: available from level 15 at the table, similar to other
                                        // mid-tier single-level enchantments.
                                        Enchantment.constantCost(15),
                                        Enchantment.constantCost(65),
                                        ANVIL_COST,
                                        EquipmentSlotGroup.ANY))
                        .exclusiveWith(enchantments.getOrThrow(ModTags.Enchantments.SOULBOUND_EXCLUSIVE))
                        .build(SOULBOUND.location()));
    }

    /** Level of Soulbound on the stack, honouring NeoForge's enchantment-level hooks. 0 if absent. */
    public static int getLevel(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        return level.registryAccess()
                .registryOrThrow(Registries.ENCHANTMENT)
                .getHolder(SOULBOUND)
                .map(holder -> stack.getEnchantmentLevel((Holder<Enchantment>) holder))
                .orElse(0);
    }

    private ModEnchantments() {
    }
}
