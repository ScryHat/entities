package dev.waywardrealms.entities.mixin;

import dev.waywardrealms.entities.EntitiesMod;
import dev.waywardrealms.entities.Guard;
import dev.waywardrealms.entities.GuardDuty;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Villager.class)
abstract class VillagerMixin extends AbstractVillager implements Guard {
    @Unique private GuardDuty waywardDuty;

    protected VillagerMixin(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    @Inject(method = "createAttributes", at = @At("RETURN"))
    private static void waywardAttributes(CallbackInfoReturnable<AttributeSupplier.Builder> ci) {
        ci.getReturnValue().add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.ATTACK_SPEED, 4);
    }

    @Override
    public Optional<GlobalPos> waywardPost() {
        return EntitiesMod.post((Villager)(Object)this);
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void waywardInteract(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> ci) {
        Villager villager = (Villager)(Object)this;
        boolean active = waywardPost().isPresent();
        if (!GuardDuty.handles(villager, player, hand, active)) return;
        if (level() instanceof ServerLevel server) {
            boolean onDuty = GuardDuty.interact(server, villager, player, active);
            if (active != onDuty) {
                EntitiesMod.setPost(villager, onDuty
                        ? Optional.of(GlobalPos.of(server.dimension(), blockPosition())) : Optional.empty());
                waywardDuty = null;
            }
        }
        ci.setReturnValue(InteractionResult.SUCCESS);
    }

    @Override
    public ItemStack getProjectile(ItemStack weapon) {
        if (weapon.getItem() instanceof CrossbowItem && waywardPost().isPresent()) return new ItemStack(Items.ARROW);
        return super.getProjectile(weapon);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        if (waywardPost().isPresent()) {
            for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                if (slot == EquipmentSlot.MAINHAND || slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                    setGuaranteedDrop(slot);
                }
            }
        }
        super.dropCustomDeathLoot(level, source, killedByPlayer);
    }

    @Inject(method = "customServerAiStep", at = @At("HEAD"), cancellable = true)
    private void waywardDefend(ServerLevel level, CallbackInfo ci) {
        var post = waywardPost();
        if (post.isEmpty()) return;
        if (waywardDuty == null) waywardDuty = new GuardDuty();
        waywardDuty.tick(level, (Villager)(Object)this, post.get());
        ci.cancel();
    }
}
