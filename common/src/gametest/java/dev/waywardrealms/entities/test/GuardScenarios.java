package dev.waywardrealms.entities.test;

import dev.waywardrealms.entities.Guard;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public final class GuardScenarios {
    private static Villager villager(GameTestHelper h) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) h.setBlock(x, 0, z, Blocks.STONE);
        Villager v = h.spawn(EntityTypes.VILLAGER, 1, 1, 3);
        v.setBaby(false);
        v.setVillagerData(v.getVillagerData().withProfession(h.getLevel().registryAccess(), VillagerProfession.NONE));
        return v;
    }

    private static void give(Villager v, Player p, Item item) {
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        p.interactOn(v, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    private static Mob hostile(GameTestHelper h, int x) {
        var mob = h.spawn(EntityTypes.HUSK, x, 1, 3);
        mob.setNoAi(true);
        mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        return mob;
    }

    public static void recruit(GameTestHelper h) {
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        var v = villager(h);
        var uuid = v.getUUID();
        v.setCustomName(Component.literal("Rowan"));
        v.getInventory().setItem(0, new ItemStack(Items.BREAD, 3));
        v.setBaby(true);
        give(v, p, Items.IRON_SWORD);
        h.assertTrue(((Guard)v).waywardPost().isEmpty() && !p.getMainHandItem().isEmpty(), "Child recruited");
        v.setBaby(false);
        v.setVillagerData(v.getVillagerData().withProfession(h.getLevel().registryAccess(), VillagerProfession.FARMER));
        give(v, p, Items.IRON_SWORD);
        h.assertTrue(((Guard)v).waywardPost().isEmpty() && !p.getMainHandItem().isEmpty(), "Farmer recruited");
        v.setTradingPlayer(null);
        v.setVillagerData(v.getVillagerData().withProfession(h.getLevel().registryAccess(), VillagerProfession.NONE));
        give(v, p, Items.IRON_SWORD);
        h.assertTrue(((Guard)v).waywardPost().isPresent() && p.getMainHandItem().isEmpty(), "Recruitment failed");
        give(v, p, Items.IRON_CHESTPLATE);
        give(v, p, Items.DIAMOND_CHESTPLATE);
        h.assertTrue(p.getInventory().countItem(Items.IRON_CHESTPLATE) == 1, "Swap lost or duplicated armor");
        var level = h.getLevel();
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        v.saveWithoutId(output);
        var restored = EntityTypes.VILLAGER.create(level, EntitySpawnReason.LOAD);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
        h.assertTrue(((Guard)restored).waywardPost().equals(((Guard)v).waywardPost()) && restored.getUUID().equals(uuid)
                && restored.getName().getString().equals("Rowan") && restored.getInventory().countItem(Items.BREAD) == 3
                && restored.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE)
                && restored.getMainHandItem().is(Items.IRON_SWORD), "State changed during round trip");
        var q = h.makeMockPlayer(GameType.SURVIVAL);
        q.setShiftKeyDown(true);
        q.interactOn(restored, InteractionHand.MAIN_HAND, Vec3.ZERO);
        h.assertTrue(((Guard)restored).waywardPost().isEmpty() && restored.getMainHandItem().isEmpty()
                && q.getInventory().countItem(Items.DIAMOND_CHESTPLATE) == 1
                && q.getInventory().countItem(Items.IRON_SWORD) == 1, "Dismissal did not return equipment");
        h.succeed();
    }

    public static void melee(GameTestHelper h) {
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        var v = villager(h);
        var target = hostile(h, 2);
        Item[] weapons = {Items.IRON_SWORD, Items.IRON_AXE, Items.IRON_SPEAR, Items.TRIDENT, Items.MACE};
        for (int i = 0; i < weapons.length; i++) {
            Item item = weapons[i];
            int tick = 1 + i * 26;
            h.runAtTickTime(tick, () -> {
                target.setHealth(target.getMaxHealth());
                target.setPos(v.position().add(item == Items.IRON_SPEAR ? 2 : 1, 0, 0));
                give(v, p, item);
            });
            h.runAtTickTime(tick + 24, () -> h.assertTrue(v.getMainHandItem().is(item)
                    && target.getHealth() < target.getMaxHealth() - 1, "Missing melee damage: " + item));
        }
        h.runAtTickTime(132, h::succeed);
    }

    public static void bow(GameTestHelper h) { projectile(h, Items.BOW); }
    public static void crossbow(GameTestHelper h) { projectile(h, Items.CROSSBOW); }
    public static void trident(GameTestHelper h) { projectile(h, Items.TRIDENT); }

    private static void projectile(GameTestHelper h, Item item) {
        var v = villager(h);
        give(v, h.makeMockPlayer(GameType.SURVIVAL), item);
        var target = hostile(h, 6);
        h.succeedWhen(() -> h.assertTrue(target.getHealth() < target.getMaxHealth()
                && v.distanceToSqr(target) > 9 && v.getMainHandItem().is(item), "No ranged hit from " + item));
    }

    public static void mounted(GameTestHelper h) {
        var v = villager(h);
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        give(v, p, Items.IRON_SWORD);
        var horse = h.spawn(EntityTypes.HORSE, 1, 1, 4);
        horse.setBaby(false);
        horse.tameWithName(p);
        horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        give(v, p, Items.STICK);
        h.assertTrue(v.getControlledVehicle() == horse, "Guard not controlling horse");
        var level = h.getLevel();
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        h.assertTrue(horse.save(output), "Could not save mounted guard");
        var loaded = EntityType.loadEntityRecursive(EntityTypes.HORSE, output.buildResult(), level,
                EntitySpawnReason.LOAD, entity -> entity);
        h.assertTrue(loaded != null && loaded.getPassengers().size() == 1
                && loaded.getControllingPassenger() instanceof Villager rider && rider.getUUID().equals(v.getUUID())
                && ((Guard)rider).waywardPost().equals(((Guard)v).waywardPost())
                && rider.getMainHandItem().is(Items.IRON_SWORD), "Mounted guard lost on load");
        var start = horse.position();
        var target = hostile(h, 6);
        h.succeedWhen(() -> {
            h.assertTrue(horse.position().distanceToSqr(start) > 4 && target.getHealth() < target.getMaxHealth()
                    && v.getControlledVehicle() == horse, "No mounted pursuit and hit");
            give(v, p, Items.STICK);
            h.assertTrue(!v.isPassenger(), "Failed to dismount");
        });
    }

    public static void defense(GameTestHelper h) {
        var v = villager(h);
        give(v, h.makeMockPlayer(GameType.SURVIVAL), Items.BOW);
        var friend = h.spawn(EntityTypes.VILLAGER, 2, 1, 3);
        friend.setNoAi(true);
        var target = hostile(h, 6);
        for (int y = 1; y <= 4; y++) h.setBlock(4, y, 3, Blocks.STONE);
        h.runAtTickTime(40, () -> {
            h.assertTrue(v.getTarget() == null && target.getHealth() == target.getMaxHealth(), "Attack through wall");
            for (int y = 1; y <= 4; y++) h.setBlock(4, y, 3, Blocks.AIR);
        });
        h.runAtTickTime(80, () -> {
            h.assertTrue(v.getTarget() == target && friend.getHealth() == friend.getMaxHealth()
                    && target.getHealth() == target.getMaxHealth(), "Unsafe line of fire");
            friend.setPos(v.position().add(0, 0, 2));
        });
        h.succeedWhen(() -> h.assertTrue(target.getHealth() < target.getMaxHealth()
                && friend.getHealth() == friend.getMaxHealth(), "Failed to resume defense"));
    }
}
