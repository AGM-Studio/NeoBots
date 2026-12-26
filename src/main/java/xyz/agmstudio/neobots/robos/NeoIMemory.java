package xyz.agmstudio.neobots.robos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public interface NeoIMemory {
    @Nullable BlockPos getMemoryPos();
    Direction getMemorySide();
    void setMemoryPos(@Nullable BlockPos pos, @Nullable Direction side);

    @Nullable UUID getMemoryEntity();
    void setMemoryEntity(@Nullable UUID uuid);
    default @Nullable Entity getMemoryEntity(ServerLevel level) {
        UUID uuid = getMemoryEntity();
        return uuid == null ? null : level.getEntity(uuid);
    }
}