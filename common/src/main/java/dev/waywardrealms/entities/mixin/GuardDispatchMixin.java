package dev.waywardrealms.entities.mixin;

import dev.waywardrealms.entities.Guard;
import dev.waywardrealms.entities.client.GuardRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
abstract class GuardDispatchMixin {
    @Unique private GuardRenderer waywardRenderer;

    @ModifyArg(method = "onResourceManagerReload", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderers;createEntityRenderers(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;)Ljava/util/Map;"))
    private EntityRendererProvider.Context waywardBake(EntityRendererProvider.Context context) {
        waywardRenderer = new GuardRenderer(context);
        return context;
    }

    @Inject(method = "getRenderer(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/EntityRenderer;",
            at = @At("HEAD"), cancellable = true)
    private void waywardExtract(Entity entity, CallbackInfoReturnable<EntityRenderer<?, ?>> ci) {
        if (entity instanceof Guard guard && guard.waywardPost().isPresent()) ci.setReturnValue(waywardRenderer);
    }

    @Inject(method = "getRenderer(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;)Lnet/minecraft/client/renderer/entity/EntityRenderer;",
            at = @At("HEAD"), cancellable = true)
    private void waywardSubmit(EntityRenderState state, CallbackInfoReturnable<EntityRenderer<?, ?>> ci) {
        if (state instanceof GuardRenderer.State) ci.setReturnValue(waywardRenderer);
    }
}
