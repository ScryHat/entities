package dev.waywardrealms.entities.test;

import dev.waywardrealms.entities.Guard;
import dev.waywardrealms.entities.client.GuardRenderer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class GuardClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            int id = world.getServer().computeOnServer(server -> {
                var level = connection.getServerLevel();
                var player = connection.getServerPlayer();
                var v = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
                v.setPos(player.position().add(0, 0, 3));
                v.setYRot(180);
                v.setYBodyRot(180);
                v.setYHeadRot(180);
                if (!level.addFreshEntity(v)) throw new AssertionError("Cannot add villager");
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                player.interactOn(v, InteractionHand.MAIN_HAND, Vec3.ZERO);
                return v.getId();
            });
            context.waitFor(client -> client.level.getEntity(id) instanceof Guard g && g.waywardPost().isPresent());
            context.runOnClient(client -> {
                client.player.setYRot(0);
                client.player.setXRot(12);
            });
            context.waitTicks(12);
            context.takeScreenshot("guard-recruited");
            world.getServer().runOnServer(server -> {
                var v = (Villager)connection.getServerLevel().getEntity(id);
                var player = connection.getServerPlayer();
                for (var item : new Item[]{Items.IRON_HELMET, Items.DIAMOND_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS}) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
                    player.interactOn(v, InteractionHand.MAIN_HAND, Vec3.ZERO);
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
            context.waitFor(client -> client.level.getEntity(id) instanceof Villager v
                    && ((Guard)v).waywardPost().isPresent() && v.getItemBySlot(EquipmentSlot.FEET).is(Items.IRON_BOOTS));
            context.runOnClient(client -> {
                var v = (Villager)client.level.getEntity(id);
                var dispatcher = client.getEntityRenderDispatcher();
                if (!(dispatcher.extractEntity(v, 0) instanceof GuardRenderer.State state)
                        || !(dispatcher.getRenderer(state) instanceof GuardRenderer renderer)
                        || client.getResourceManager().getResource(renderer.getTextureLocation(state)).isEmpty()
                        || !state.headEquipment.is(Items.IRON_HELMET) || !state.chestEquipment.is(Items.DIAMOND_CHESTPLATE)
                        || !state.legsEquipment.is(Items.IRON_LEGGINGS) || !state.feetEquipment.is(Items.IRON_BOOTS)
                        || !state.getMainHandItemStack().is(Items.IRON_SWORD) || state.getMainHandItemState().isEmpty()) {
                    throw new AssertionError("Missing guard renderer, skin, armor or held equipment");
                }
            });
            context.waitTicks(5);
            context.takeScreenshot("guard-armored");
            world.getServer().runOnServer(server -> {
                var player = connection.getServerPlayer();
                player.setShiftKeyDown(true);
                player.interactOn(connection.getServerLevel().getEntity(id), InteractionHand.MAIN_HAND, Vec3.ZERO);
                player.setShiftKeyDown(false);
            });
            context.waitFor(client -> client.level.getEntity(id) instanceof Villager v
                    && client.getEntityRenderDispatcher().extractEntity(v, 0) instanceof VillagerRenderState);
        }
    }
}
