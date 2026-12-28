package dev.waywardrealms.entities;

import java.util.Optional;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.villager.Villager;

public final class EntitiesMod implements ModInitializer {
    private static final AttachmentType<GlobalPos> POST = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath("wayward_realms_entities", "post"),
            builder -> builder.persistent(GlobalPos.CODEC).syncWith(GlobalPos.STREAM_CODEC, AttachmentSyncPredicate.all()));

    @Override public void onInitialize() {}

    public static Optional<GlobalPos> post(Villager v) {
        return Optional.ofNullable(v.getAttached(POST));
    }

    public static void setPost(Villager v, Optional<GlobalPos> post) {
        v.setAttached(POST, post.orElse(null));
    }
}
