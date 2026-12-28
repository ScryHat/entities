package dev.waywardrealms.entities;

import java.util.Optional;
import net.minecraft.core.GlobalPos;

public interface Guard {
    Optional<GlobalPos> waywardPost();
}
