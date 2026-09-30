package com.skyframework.soulbound.gametest;

import com.skyframework.soulbound.SoulboundConfig;
import com.skyframework.soulbound.SoulboundMod;
import com.skyframework.soulbound.enchantment.ModEnchantments;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Automated checks run by {@code ./gradlew runGameTestServer}. They kill a mock player for real
 * ({@code ServerPlayer#die} → drops → {@code PlayerList#respawn}), so the whole event chain is exercised.
 */
@GameTestHolder(SoulboundMod.MOD_ID)
@SuppressWarnings("removal") // makeMockServerPlayerInLevel is the only mock-player helper in 1.21.1
@PrefixGameTestTemplate(false)
public final class SoulboundGameTests {
    private static final String EMPTY = "empty";
    private static final int CHEST_SLOT = 38; // 36 feet, 37 legs, 38 chest, 39 head
    private static final int OFFHAND_SLOT = 40;

    @GameTest(template = EMPTY)
    public static void enchantmentDefinition(GameTestHelper helper) {
        Registry<Enchantment> registry = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> soulbound = registry.getHolderOrThrow(ModEnchantments.SOULBOUND);
        Holder<Enchantment> vanishing = registry.getHolderOrThrow(Enchantments.VANISHING_CURSE);

        helper.assertTrue(soulbound.value().getMaxLevel() == 1, "max level should be 1");
        helper.assertFalse(Enchantment.areCompatible(soulbound, vanishing), "must be incompatible with Curse of Vanishing");
        helper.assertTrue(soulbound.is(EnchantmentTags.IN_ENCHANTING_TABLE), "missing from #in_enchanting_table");
        helper.assertTrue(soulbound.is(EnchantmentTags.ON_RANDOM_LOOT), "missing from #on_random_loot");
        helper.assertTrue(soulbound.is(EnchantmentTags.TRADEABLE), "missing from #tradeable");
        helper.assertFalse(soulbound.is(EnchantmentTags.TREASURE), "must not be treasure");

        for (var item : List.of(Items.DIAMOND_SWORD, Items.NETHERITE_AXE, Items.IRON_PICKAXE, Items.DIAMOND_CHESTPLATE,
                Items.TURTLE_HELMET, Items.SHIELD, Items.BOW, Items.CROSSBOW, Items.TRIDENT, Items.MACE, Items.ELYTRA,
                Items.FISHING_ROD)) {
            helper.assertTrue(soulbound.value().isSupportedItem(new ItemStack(item)), "should support " + item);
        }
        helper.assertFalse(soulbound.value().isSupportedItem(new ItemStack(Items.DIRT)), "should not support dirt");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void keptInSameSlotAndNotDropped(GameTestHelper helper) {
        withKeepInventory(helper, false, () -> {
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            Inventory inv = player.getInventory();
            inv.setItem(5, soulbound(helper, Items.DIAMOND_SWORD));
            inv.setItem(CHEST_SLOT, soulbound(helper, Items.DIAMOND_CHESTPLATE));
            inv.setItem(OFFHAND_SLOT, soulbound(helper, Items.SHIELD));
            inv.setItem(20, soulbound(helper, Items.ELYTRA));
            inv.setItem(0, new ItemStack(Items.DIRT, 16));

            ServerPlayer respawned = dieAndRespawn(helper, player, (ground) -> {
                helper.assertTrue(countOnGround(ground, Items.DIRT) == 16, "normal items must still drop");
                helper.assertTrue(countOnGround(ground, Items.DIAMOND_SWORD) + countOnGround(ground, Items.DIAMOND_CHESTPLATE)
                        + countOnGround(ground, Items.SHIELD) + countOnGround(ground, Items.ELYTRA) == 0,
                        "Soulbound items must not drop");
            });

            Inventory after = respawned.getInventory();
            assertSoulbound(helper, after.getItem(5), Items.DIAMOND_SWORD, "main slot 5");
            assertSoulbound(helper, after.getItem(CHEST_SLOT), Items.DIAMOND_CHESTPLATE, "chest slot");
            assertSoulbound(helper, after.getItem(OFFHAND_SLOT), Items.SHIELD, "offhand");
            assertSoulbound(helper, after.getItem(20), Items.ELYTRA, "main slot 20");
            helper.assertTrue(after.countItem(Items.DIRT) == 0, "non-Soulbound items must not come back");
            helper.assertTrue(after.countItem(Items.DIAMOND_SWORD) == 1, "sword duplicated");
            helper.assertFalse(respawned.getPersistentData().contains(SoulboundMod.MOD_ID + ":kept_items"), "pending data left behind");
            disconnect(helper, respawned);
        });
    }

    @GameTest(template = EMPTY)
    public static void keepInventoryDoesNothingExtra(GameTestHelper helper) {
        withKeepInventory(helper, true, () -> {
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            player.getInventory().setItem(3, soulbound(helper, Items.IRON_SWORD));
            player.getInventory().setItem(4, new ItemStack(Items.DIRT, 8));

            ServerPlayer respawned = dieAndRespawn(helper, player, (ground) ->
                    helper.assertTrue(ground.isEmpty(), "nothing should drop with keepInventory"));

            assertSoulbound(helper, respawned.getInventory().getItem(3), Items.IRON_SWORD, "slot 3");
            helper.assertTrue(respawned.getInventory().countItem(Items.IRON_SWORD) == 1, "sword duplicated with keepInventory");
            helper.assertTrue(respawned.getInventory().countItem(Items.DIRT) == 8, "keepInventory must keep everything");
            disconnect(helper, respawned);
        });
    }

    @GameTest(template = EMPTY)
    public static void durabilityLossWhenEnabled(GameTestHelper helper) {
        boolean oldEnabled = SoulboundConfig.DURABILITY_LOSS_ENABLED.get();
        int oldPercent = SoulboundConfig.DURABILITY_LOSS_PERCENT.get();
        SoulboundConfig.DURABILITY_LOSS_ENABLED.set(true);
        SoulboundConfig.DURABILITY_LOSS_PERCENT.set(10);
        try {
            withKeepInventory(helper, false, () -> {
                ServerPlayer player = helper.makeMockServerPlayerInLevel();
                ItemStack sword = soulbound(helper, Items.DIAMOND_SWORD);
                ItemStack worn = soulbound(helper, Items.IRON_PICKAXE);
                worn.setDamageValue(worn.getMaxDamage() - 2);
                player.getInventory().setItem(0, sword);
                player.getInventory().setItem(1, worn);

                ServerPlayer respawned = dieAndRespawn(helper, player, ground -> { });
                ItemStack swordAfter = respawned.getInventory().getItem(0);
                ItemStack wornAfter = respawned.getInventory().getItem(1);
                int expected = (int) Math.ceil(Items.DIAMOND_SWORD.getDefaultInstance().getMaxDamage() * 0.10);
                helper.assertTrue(swordAfter.getDamageValue() == expected,
                        "expected " + expected + " damage, got " + swordAfter.getDamageValue());
                helper.assertTrue(wornAfter.getDamageValue() == wornAfter.getMaxDamage() - 1, "must never break the item");
                disconnect(helper, respawned);
            });
        } finally {
            SoulboundConfig.DURABILITY_LOSS_ENABLED.set(oldEnabled);
            SoulboundConfig.DURABILITY_LOSS_PERCENT.set(oldPercent);
        }
    }

    @GameTest(template = EMPTY)
    public static void waystonesWarpStoneOptional(GameTestHelper helper) {
        var warpStoneId = ResourceLocation.fromNamespaceAndPath("waystones", "warp_stone");
        Holder<Enchantment> soulbound = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(ModEnchantments.SOULBOUND);
        if (ModList.get().isLoaded("waystones")) {
            var warpStone = BuiltInRegistries.ITEM.getOptional(warpStoneId);
            helper.assertTrue(warpStone.isPresent(), "Waystones loaded but " + warpStoneId + " is not registered");
            helper.assertTrue(soulbound.value().isSupportedItem(new ItemStack(warpStone.get())), "Warp Stone should accept Soulbound");
            SoulboundMod.LOGGER.info("Waystones present: Warp Stone accepts Soulbound");
        } else {
            helper.assertFalse(BuiltInRegistries.ITEM.containsKey(warpStoneId), "unexpected warp stone");
            SoulboundMod.LOGGER.info("Waystones absent: optional tag entry skipped, tag loaded fine");
        }
        helper.succeed();
    }

    // --- helpers -------------------------------------------------------------------------------------

    private interface GroundCheck {
        void check(List<ItemEntity> ground);
    }

    private static ServerPlayer dieAndRespawn(GameTestHelper helper, ServerPlayer player, GroundCheck groundCheck) {
        // Mock players join at world spawn; move each one into its own test structure so that
        // parallel tests don't see each other's drops.
        Vec3 deathPos = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
        player.teleportTo(helper.getLevel(), deathPos.x, deathPos.y, deathPos.z, 0, 0);
        AABB area = new AABB(deathPos, deathPos).inflate(3);
        player.kill();
        helper.assertTrue(player.isDeadOrDying(), "mock player did not die");

        List<ItemEntity> ground = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area);
        groundCheck.check(ground);
        ground.forEach(Entity::discard);

        return helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
    }

    private static int countOnGround(List<ItemEntity> ground, net.minecraft.world.item.Item item) {
        return ground.stream().filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static ItemStack soulbound(GameTestHelper helper, net.minecraft.world.item.Item item) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(ModEnchantments.SOULBOUND), 1);
        return stack;
    }

    private static void assertSoulbound(GameTestHelper helper, ItemStack stack, net.minecraft.world.item.Item item, String where) {
        helper.assertTrue(stack.is(item), where + ": expected " + item + " but found " + stack);
        helper.assertTrue(ModEnchantments.getLevel(helper.getLevel(), stack) == 1, where + ": lost the enchantment");
    }

    private static void withKeepInventory(GameTestHelper helper, boolean value, Runnable body) {
        MinecraftServer server = helper.getLevel().getServer();
        GameRules.BooleanValue rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean old = rule.get();
        rule.set(value, server);
        try {
            body.run();
            helper.succeed();
        } finally {
            rule.set(old, server);
        }
    }

    private static void disconnect(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    private SoulboundGameTests() {
    }
}
