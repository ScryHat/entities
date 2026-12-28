package dev.waywardrealms.entities;

import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.npc.villager.Villager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod("wayward_realms_entities")
public final class EntitiesMod {
    private static final AttachmentType<GlobalPos> POST = AttachmentType.builder(holder -> {
        Villager v = (Villager)holder;
        return GlobalPos.of(v.level().dimension(), v.blockPosition());
    }).serialize(GlobalPos.MAP_CODEC).sync(GlobalPos.STREAM_CODEC).build();

    public EntitiesMod(IEventBus bus) {
        var types = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, "wayward_realms_entities");
        types.register("post", () -> POST);
        types.register(bus);
    }

    public static Optional<GlobalPos> post(Villager v) {
        return v.getExistingData(POST);
    }

    public static void setPost(Villager v, Optional<GlobalPos> post) {
        if (post.isPresent()) v.setData(POST, post.get());
        else v.removeData(POST);
    }
}
