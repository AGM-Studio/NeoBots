package xyz.agmstudio.neobots.modules.abstracts.task;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleBlockPosData;
import xyz.agmstudio.neobots.robos.NeoBotCrash;
import xyz.agmstudio.neobots.robos.NeoBotEntity;
import xyz.agmstudio.neobots.robos.roller.NeoBotRollerEntity;
import xyz.agmstudio.neobots.utils.NeoBotFakePlayer;
import xyz.agmstudio.neobots.utils.NeoBotsHelper;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public abstract class BlockBreakTask<D extends ModuleBlockPosData> extends ModuleTask<D> {
    protected final double reachSqr;
    protected final float speedMultiplier;
    protected float progress = 0.0F;
    protected int lastStage = -1;
    protected boolean finished = false;
    protected BlockPos activeTarget = null;

    public BlockBreakTask(NeoBotEntity bot, D data, double reachSqr, float speedMultiplier) {
        super(bot, data);
        this.reachSqr = reachSqr;
        this.speedMultiplier = speedMultiplier;
    }

    protected boolean shouldSkipIfNotMatched() { return true; }
    protected boolean shouldPickupDrops() { return false; }
    protected ItemStack getBlockFilter() { return ItemStack.EMPTY; }

    protected void setBreakingAnim(boolean active) {
        if (bot instanceof NeoBotRollerEntity roller) roller.setBreaking(active);
    }

    protected void clearBreakProgress() {
        if (bot.level() instanceof ServerLevel level && activeTarget != null && lastStage != -1) {
            level.destroyBlockProgress(bot.getId(), activeTarget, -1);
            lastStage = -1;
        }
        setBreakingAnim(false);
    }

    @Override public void load(@NotNull CompoundTag tag) { this.progress = tag.getFloat("progress"); }
    @Override public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("progress", progress);
        return tag;
    }

    @Override public void onStart() {
        activeTarget = data.resolveTarget(bot);
        if (activeTarget == null || !data.isSameDimension(bot.level().dimension()))
            throw NeoBotCrash.TARGET_INACCESSIBLE;
    }

    @Override public void onStop() { clearBreakProgress(); }
    @Override public void onFinish() { clearBreakProgress(); }
    @Override public boolean isDone() { return activeTarget == null || finished; }

    @Override public void tick() {
        if (activeTarget == null || !(bot.level() instanceof ServerLevel serverLevel)) return;
        if (!data.isSameDimension(serverLevel.dimension()) || activeTarget.distSqr(bot.blockPosition()) > reachSqr)
            throw NeoBotCrash.TARGET_INACCESSIBLE;

        BlockState state = serverLevel.getBlockState(activeTarget);
        if (state.isAir() || state.getDestroySpeed(serverLevel, activeTarget) < 0) {
            if (shouldSkipIfNotMatched()) finished = true;
            clearBreakProgress();
            progress = 0.0F;
            return;
        }

        ItemStack filter = getBlockFilter();
        if (!filter.isEmpty()) {
            ItemStack blockItem = state.getBlock().asItem() != Items.AIR
                    ? new ItemStack(state.getBlock())
                    : ItemStack.EMPTY;
            if (!NeoBotsHelper.matchesFilter(serverLevel, blockItem, filter)) {
                if (shouldSkipIfNotMatched()) finished = true;
                clearBreakProgress();
                progress = 0.0F;
                return;
            }
        }

        bot.lookAt(EntityAnchorArgument.Anchor.EYES, activeTarget.getCenter());
        setBreakingAnim(true);

        NeoBotFakePlayer fake = bot.getFakePlayer(serverLevel);
        progress += state.getDestroyProgress(fake, serverLevel, activeTarget) * speedMultiplier;

        int stage = Math.min(9, (int) (progress * 10.0F));
        if (stage != lastStage) {
            serverLevel.destroyBlockProgress(bot.getId(), activeTarget, stage);
            lastStage = stage;
        }

        if (progress >= 1.0F) {
            if (shouldPickupDrops()) {
                AABB area = new AABB(activeTarget).inflate(1.5);
                Set<UUID> existing = new HashSet<>();
                for (ItemEntity item : serverLevel.getEntitiesOfClass(ItemEntity.class, area))
                    existing.add(item.getUUID());  // Remembering items from before to avoid picking those up

                fake.gameMode.destroyBlock(activeTarget);
                fake.syncTo(bot);

                InvWrapper botInv = new InvWrapper(bot.getInventory());
                for (ItemEntity item: serverLevel.getEntitiesOfClass(ItemEntity.class, area)) {
                    if (existing.contains(item.getUUID()) || !item.isAlive()) continue;
                    ItemStack remainder = ItemHandlerHelper.insertItem(botInv, item.getItem(), false);
                    if (remainder.isEmpty()) item.discard();
                    else item.setItem(remainder);
                }
            } else {
                fake.gameMode.destroyBlock(activeTarget);
                fake.syncTo(bot);
            }
            clearBreakProgress();
            finished = true;
        } else setDirty();
    }

    @Override protected Object @NotNull [] getTranslateArgs() {
        BlockPos pos = activeTarget != null ? activeTarget : data.resolveTarget(bot);
        return new Object[]{pos == null ? "?" : pos.toShortString()};
    }

    public static abstract class Advanced<D extends ModuleBlockPosData> extends BlockBreakTask<D> {
        private Vec3 standTarget = null;

        public Advanced(NeoBotEntity bot, D data, double reachSqr, float speedMultiplier) {
            super(bot, data, reachSqr, speedMultiplier);
        }

        @Override public void onStart() {
            super.onStart();
            if (activeTarget != null) {
                standTarget = NeoBotsHelper.findStandPos(bot.level(), activeTarget, data.resolveSide(bot), bot.blockPosition());
                if (bot.position().distanceTo(standTarget) > 0.02)
                    bot.getNavigation().moveTo(standTarget.x, standTarget.y, standTarget.z, 0, 1.0);
            }
        }

        @Override public void tick() {
            if (standTarget == null) return;
            if (!bot.getNavigation().isDone()) return;

            Vec3 delta = standTarget.subtract(bot.position());
            if (delta.lengthSqr() < 0.02) {
                bot.setDeltaMovement(Vec3.ZERO);
                super.tick();
            } else {
                double speed = bot.getAttributeValue(Attributes.MOVEMENT_SPEED) / 2.0;
                double maxStep = Math.min(speed, Math.sqrt(delta.lengthSqr()));
                Vec3 motion = delta.normalize().scale(maxStep);
                bot.setDeltaMovement(motion.x, bot.getDeltaMovement().y, motion.z);
            }
        }

        @Override protected @NotNull Component getOnGoingStatus() {
            if (!bot.getNavigation().isDone() && activeTarget != null)
                return Component.translatable("module.create_neobots." + getType() + ".status.on_the_way",
                        activeTarget.toShortString()).withStyle(getStatusStyle());
            return super.getOnGoingStatus();
        }
    }
}