package xyz.agmstudio.neobots.robos.roller.brass;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleItem;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleTier;
import xyz.agmstudio.neobots.robos.NeoIMemory;
import xyz.agmstudio.neobots.robos.roller.NeoBotRollerEntity;

import java.util.UUID;

public class BrassRoller extends NeoBotRollerEntity implements NeoIMemory {
    public BrassRoller(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override public int getBaseModuleSlots() {
        return 10;
    }

    @Override public int getUpgradeSlots() {
        return 6;
    }

    @Override public boolean canExecute(@NotNull ModuleItem<?, ?> module) {
        return module.getTier() == ModuleTier.BRASS || module.getTier() == ModuleTier.ANDESITE;
    }

    // Memory
    private @Nullable BlockPos memoryPos = null;
    private Direction memorySide = Direction.UP;
    private @Nullable UUID memoryEntity = null;

    public @Nullable BlockPos getMemoryPos() { return memoryPos; }
    public Direction getMemorySide() { return memorySide; }
    public void setMemoryPos(@Nullable BlockPos pos, Direction side) {
        this.memoryPos = pos;
        this.memorySide = side != null ? side : Direction.UP;
    }
    public @Nullable UUID getMemoryEntity() { return memoryEntity; }
    public void setMemoryEntity(@Nullable UUID uuid) { this.memoryEntity = uuid; }
}