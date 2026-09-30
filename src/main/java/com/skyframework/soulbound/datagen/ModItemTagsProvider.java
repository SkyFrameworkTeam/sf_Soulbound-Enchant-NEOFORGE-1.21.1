package com.skyframework.soulbound.datagen;

import com.skyframework.soulbound.ModTags;
import com.skyframework.soulbound.SoulboundMod;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public final class ModItemTagsProvider extends ItemTagsProvider {
    /** Verified against waystones-neoforge-1.21.1-21.1.46.jar (item.waystones.warp_stone, tag waystones:warp_stones). */
    private static final ResourceLocation WAYSTONES_WARP_STONE =
            ResourceLocation.fromNamespaceAndPath("waystones", "warp_stone");

    public ModItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                               CompletableFuture<TagsProvider.TagLookup<Block>> blockTags,
                               ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, blockTags, SoulboundMod.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(ModTags.Items.SOULBOUND_ENCHANTABLE)
                // Vanilla: armour, melee weapons (swords, axes, mace), mining tools, ranged weapons, trident...
                .addTag(ItemTags.ARMOR_ENCHANTABLE)
                .addTag(ItemTags.WEAPON_ENCHANTABLE)
                .addTag(ItemTags.MINING_ENCHANTABLE)
                .addTag(ItemTags.BOW_ENCHANTABLE)
                .addTag(ItemTags.CROSSBOW_ENCHANTABLE)
                .addTag(ItemTags.TRIDENT_ENCHANTABLE)
                .addTag(ItemTags.MACE_ENCHANTABLE)
                .addTag(ItemTags.FISHING_ENCHANTABLE)
                // ...plus the whole "has durability" set, which is where vanilla puts shields and elytra
                // and where mods register their breakable gear.
                .addTag(ItemTags.DURABILITY_ENCHANTABLE)
                .add(Items.SHIELD, Items.ELYTRA)
                // Common (c:) tags so other mods' tools, weapons and armour are covered out of the box.
                .addOptionalTag(Tags.Items.TOOLS)
                .addOptionalTag(Tags.Items.ARMORS)
                .addOptionalTag(Tags.Items.MELEE_WEAPON_TOOLS)
                .addOptionalTag(Tags.Items.RANGED_WEAPON_TOOLS)
                .addOptionalTag(Tags.Items.MINING_TOOL_TOOLS)
                .addOptionalTag(Tags.Items.TOOLS_SHIELD)
                .addOptionalTag(Tags.Items.TOOLS_BOW)
                .addOptionalTag(Tags.Items.TOOLS_CROSSBOW)
                .addOptionalTag(Tags.Items.TOOLS_SPEAR)
                .addOptionalTag(Tags.Items.TOOLS_MACE)
                // Waystones compat: optional ("required": false) so the tag still loads without Waystones.
                .addOptional(WAYSTONES_WARP_STONE);
    }
}
