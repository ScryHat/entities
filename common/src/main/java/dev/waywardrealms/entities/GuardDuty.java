package dev.waywardrealms.entities;

import java.util.Comparator;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GuardDuty {
    private static final int RADIUS = 16;
    private int cooldown;
    private int searchDelay;

    private static boolean weapon(ItemStack stack) {
        return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SPEARS)
                || stack.is(Items.MACE) || stack.is(Items.TRIDENT)
                || stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem
                || stack.has(DataComponents.WEAPON);
    }

    private static EquipmentSlot slot(Villager villager, ItemStack stack) {
        if (weapon(stack)) return EquipmentSlot.MAINHAND;
        var armor = stack.get(DataComponents.EQUIPPABLE);
        return armor != null && armor.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR
                && armor.assetId().isPresent() && armor.canBeEquippedBy(villager.typeHolder()) ? armor.slot() : null;
    }

    public static boolean handles(Villager v, Player player, InteractionHand hand, boolean active) {
        if (hand != InteractionHand.MAIN_HAND || !v.isAlive() || v.isTrading() || v.isSleeping()
                || v.isBaby() || v.isNoAi() || player.isSpectator()) return false;
        ItemStack item = player.getMainHandItem();
        if (active) return slot(v, item) != null || item.is(Items.STICK)
                || (item.isEmpty() && player.isSecondaryUseActive());
        if (!weapon(item) || v.isPassenger() || !v.getVillagerData().profession().is(VillagerProfession.NONE)
                || v.getVillagerXp() != 0 || v.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE)) return false;
        for (EquipmentSlot s : EquipmentSlot.VALUES) {
            if (!v.getItemBySlot(s).isEmpty()) return false;
        }
        return true;
    }

    public static boolean interact(ServerLevel level, Villager v, Player player, boolean active) {
        ItemStack item = player.getMainHandItem();
        if (item.is(Items.STICK)) {
            if (v.getVehicle() instanceof Horse) {
                v.getNavigation().stop();
                v.stopRiding();
            } else if (!v.isPassenger()) {
                level.getEntitiesOfClass(Horse.class, v.getBoundingBox().inflate(4), horse ->
                        horse.isAlive() && horse.isTamed() && horse.isSaddled() && !horse.isBaby()
                        && !horse.isVehicle() && !horse.isLeashed() && !horse.isNoAi()
                        && horse.getOwnerReference() != null && horse.getOwnerReference().matches(player)
                        && v.distanceToSqr(horse) <= 16 && v.hasLineOfSight(horse))
                        .stream().min(Comparator.comparingDouble(v::distanceToSqr)).ifPresent(horse -> {
                            v.getNavigation().stop();
                            if (v.startRiding(horse)) horse.getNavigation().stop();
                        });
            }
            return true;
        }
        v.stopUsingItem();
        if (item.isEmpty()) {
            v.getNavigation().stop();
            if (v.getVehicle() instanceof Horse) v.stopRiding();
            v.setTarget(null);
            for (EquipmentSlot s : EquipmentSlot.VALUES) {
                if (s == EquipmentSlot.MAINHAND || s.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                    exchange(v, player, s, ItemStack.EMPTY);
                }
            }
            v.refreshBrain(level);
            return false;
        }
        if (!active) {
            v.getBrain().stopAll(level, v);
            v.releasePoi(MemoryModuleType.POTENTIAL_JOB_SITE);
            v.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
            v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            v.getNavigation().stop();
        }
        exchange(v, player, slot(v, item), item.consumeAndReturn(1, player));
        v.playSound(SoundEvents.VILLAGER_YES, 1, 1);
        return true;
    }

    private static void exchange(Villager v, Player player, EquipmentSlot slot, ItemStack next) {
        ItemStack old = v.getItemBySlot(slot);
        v.setItemSlot(slot, next);
        if (!old.isEmpty()) player.getInventory().placeItemBackInInventory(old);
    }

    public void tick(ServerLevel level, Villager v, GlobalPos post) {
        if (cooldown > 0) cooldown--;
        if (v.getVehicle() instanceof Horse horse && !horse.isSaddled()) {
            horse.getNavigation().stop();
            v.stopRiding();
        }
        if (v.isInWater()) v.getJumpControl().jump();
        Vec3 home = Vec3.atBottomCenterOf(post.pos());
        boolean nearPost = post.dimension().equals(level.dimension()) && v.position().distanceToSqr(home) < 24 * 24;
        LivingEntity target = v.getTarget();
        if (target != null && (!nearPost || !threat(v, target, home) || !v.hasLineOfSight(target))) {
            v.setTarget(null);
            v.stopUsingItem();
            v.getNavigation().stop();
            target = null;
        }
        if (target == null && nearPost && --searchDelay <= 0) {
            searchDelay = 10;
            target = level.getEntitiesOfClass(Mob.class, new AABB(post.pos()).inflate(RADIUS),
                    mob -> threat(v, mob, home) && v.hasLineOfSight(mob))
                    .stream().min(Comparator.comparingDouble(v::distanceToSqr)).orElse(null);
            v.setTarget(target);
        }
        if (target == null) {
            if (post.dimension().equals(level.dimension()) && v.position().distanceToSqr(home) > 4 && v.tickCount % 20 == 0) {
                v.getNavigation().moveTo(home.x, home.y, home.z, 0.65);
            }
            return;
        }
        v.getLookControl().setLookAt(target, 40, 40);
        ItemStack item = v.getMainHandItem();
        double distance = v.distanceToSqr(target);
        boolean ranged = item.getItem() instanceof BowItem || item.getItem() instanceof CrossbowItem
                || (item.is(Items.TRIDENT) && distance > 9);
        var range = item.get(DataComponents.ATTACK_RANGE);
        boolean inReach = ranged ? distance <= 14 * 14 : range != null
                ? range.isInRange(v, target.getBoundingBox(), 0) : v.isWithinMeleeAttackRange(target);
        if (!inReach) {
            v.stopUsingItem();
            if (v.tickCount % 5 == 0 || v.getNavigation().isDone()) {
                if (range != null && target.getBoundingBox().distanceToSqr(v.getEyePosition())
                        < Math.pow(range.effectiveMinRange(v), 2)) {
                    Vec3 retreat = v.position().subtract(target.position()).horizontal().normalize().scale(2).add(v.position());
                    v.getNavigation().moveTo(retreat.x, retreat.y, retreat.z, 0.6);
                } else {
                    v.getNavigation().moveTo(target, 0.85);
                }
            }
            return;
        }
        v.getNavigation().stop();
        if (cooldown > 0) return;
        if (ranged) {
            if (clearShot(level, v, target)) shoot(level, v, target, item);
        } else {
            v.stopUsingItem();
            v.swing(InteractionHand.MAIN_HAND);
            v.doHurtTarget(level, target);
            cooldown = (int)Math.ceil(20 / Math.max(0.1, v.getAttributeValue(Attributes.ATTACK_SPEED)));
        }
    }

    private static boolean threat(Villager v, LivingEntity mob, Vec3 home) {
        return mob instanceof Enemy && mob.level() == v.level() && mob.isAlive() && v.canAttack(mob)
                && !v.isAlliedTo(mob) && mob.position().distanceToSqr(home) <= RADIUS * RADIUS;
    }

    private static boolean clearShot(ServerLevel level, Villager v, LivingEntity target) {
        Vec3 start = v.getEyePosition();
        Vec3 end = target.getBoundingBox().getCenter();
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(0.4),
                e -> e != v && e != target && e != v.getVehicle() && (!(e instanceof Enemy) || v.isAlliedTo(e))
                        && e.getBoundingBox().inflate(0.4).clip(start, end).isPresent()).isEmpty();
    }

    private void shoot(ServerLevel level, Villager v, LivingEntity target, ItemStack item) {
        if (item.getItem() instanceof CrossbowItem crossbow) {
            if (!CrossbowItem.isCharged(item)) {
                if (!v.isUsingItem()) v.startUsingItem(InteractionHand.MAIN_HAND);
                return;
            }
            v.stopUsingItem();
            crossbow.performShooting(level, v, InteractionHand.MAIN_HAND, item, 3.15F, 1, target);
        } else {
            if (!v.isUsingItem()) v.startUsingItem(InteractionHand.MAIN_HAND);
            boolean trident = item.is(Items.TRIDENT);
            if (v.getTicksUsingItem() < (trident ? 10 : 20)) return;
            v.stopUsingItem();
            ItemStack ammo = trident ? item.copy() : new ItemStack(Items.ARROW);
            AbstractArrow arrow = trident ? new ThrownTrident(level, v, ammo)
                    : ProjectileUtil.getMobArrow(v, ammo, 1, item);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            Vec3 delta = target.getBoundingBox().getCenter().subtract(arrow.position());
            Projectile.spawnProjectileUsingShoot(arrow, level, ammo, delta.x,
                    delta.y + delta.horizontalDistance() * 0.12, delta.z, 1.8F, 1);
            v.playSound(trident ? SoundEvents.DROWNED_SHOOT : SoundEvents.SKELETON_SHOOT, 1, 1);
            item.hurtAndBreak(1, v, EquipmentSlot.MAINHAND);
        }
        cooldown = 20;
    }
}
