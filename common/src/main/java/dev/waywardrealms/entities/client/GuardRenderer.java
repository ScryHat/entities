package dev.waywardrealms.entities.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Items;

public final class GuardRenderer extends HumanoidMobRenderer<Villager, GuardRenderer.State, HumanoidModel<GuardRenderer.State>> {
    public static final class State extends HumanoidRenderState {}
    private static final Identifier SKIN = Identifier.fromNamespaceAndPath("wayward_realms_entities", "textures/entity/guard.png");

    public GuardRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
        ArmorModelSet<HumanoidModel<State>> armor = ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR,
                context.getModelSet(), HumanoidModel::new);
        addLayer(new HumanoidArmorLayer<>(this, armor, context.getEquipmentRenderer()));
    }

    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State state) { return SKIN; }

    @Override
    protected HumanoidModel.ArmPose getArmPose(Villager v, HumanoidArm arm) {
        var item = v.getItemHeldByArm(arm);
        if (item.getItem() instanceof CrossbowItem) return v.isUsingItem()
                ? HumanoidModel.ArmPose.CROSSBOW_CHARGE : HumanoidModel.ArmPose.CROSSBOW_HOLD;
        if (v.isUsingItem() && item.getItem() instanceof BowItem) return HumanoidModel.ArmPose.BOW_AND_ARROW;
        if (v.isUsingItem() && item.is(Items.TRIDENT)) return HumanoidModel.ArmPose.THROW_TRIDENT;
        return super.getArmPose(v, arm);
    }
}
