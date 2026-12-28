package xyz.agmstudio.neobots.modules.abstracts.task;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleBlockPosData;
import xyz.agmstudio.neobots.robos.NeoBotCrash;
import xyz.agmstudio.neobots.robos.NeoBotEntity;
import xyz.agmstudio.neobots.robos.NeoIMainHanded;
import xyz.agmstudio.neobots.utils.NeoBotFakePlayer;
import xyz.agmstudio.neobots.utils.NeoBotsHelper;

public abstract class BlockPlaceTask<D extends ModuleBlockPosData> extends ModuleTask<D> {
    protected final double reachSqr;
    protected boolean finished = false;
    protected BlockPos activeTarget = null;

    public BlockPlaceTask(NeoBotEntity bot, D data, double reachSqr) {
        super(bot, data);
        this.reachSqr = reachSqr;
    }

    protected boolean shouldSkipIfUnavailable() { return true; }
    protected boolean shouldSneakPlace() { return false; }

    @Override public void onStart() {
        activeTarget = data.resolveTarget(bot);
        if (activeTarget == null || !data.isSameDimension(bot.level().dimension()))
            throw NeoBotCrash.TARGET_INACCESSIBLE;
    }

    @Override public void onStop() {}
    @Override public void onFinish() {}
    @Override public boolean isDone() { return activeTarget == null || finished; }

    private @Nullable Direction findPlaceFace(ServerLevel level, BlockPos target, Direction preferredFace) {
        Direction preferredSupportDir = preferredFace.getOpposite();
        if (isValidSupport(level, target.relative(preferredSupportDir))) return preferredFace;
        for (Direction dirToSupport : Direction.values()) {
            if (dirToSupport == preferredSupportDir) continue;
            if (isValidSupport(level, target.relative(dirToSupport))) return dirToSupport.getOpposite();
        }
        return null;
    }
    private boolean isValidSupport(@NotNull ServerLevel level, BlockPos supportPos) {
        BlockState state = level.getBlockState(supportPos);
        return !state.isAir() && !state.canBeReplaced();
    }

    @Override public void tick() {
        if (activeTarget == null || !(bot.level() instanceof ServerLevel serverLevel)) return;
        if (!data.isSameDimension(serverLevel.dimension()) || activeTarget.distSqr(bot.blockPosition()) > reachSqr)
            throw NeoBotCrash.TARGET_INACCESSIBLE;

        Direction face = findPlaceFace(serverLevel, activeTarget, data.resolveSide(bot));
        if (face == null) throw NeoBotCrash.TARGET_INACCESSIBLE;
        ItemStack held = bot.getMainHandItem();
        if (held.isEmpty()
                || !serverLevel.getBlockState(activeTarget).canBeReplaced()
                || bot.getBoundingBox().intersects(new AABB(activeTarget))) {
            if (shouldSkipIfUnavailable()) finished = true;
            return;
        }

        BlockPos supportPos = activeTarget.relative(face.getOpposite());
        bot.lookAt(EntityAnchorArgument.Anchor.EYES, activeTarget.getCenter());

        NeoBotFakePlayer fake = bot.getFakePlayer(serverLevel);
        fake.setShiftKeyDown(true);

        Vec3 hitVec = Vec3.atCenterOf(supportPos).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5));
        BlockHitResult hit = new BlockHitResult(hitVec, face, supportPos, false);
        InteractionResult result = fake.getMainHandItem().useOn(new UseOnContext(fake, InteractionHand.MAIN_HAND, hit));

        fake.setShiftKeyDown(false);
        if (result.consumesAction()) {
            fake.syncTo(bot);
            if (bot instanceof NeoIMainHanded roller) roller.triggerInteractAnimation();
            finished = true;
        } else if (shouldSkipIfUnavailable()) finished = true;
    }

    @Override protected Object @NotNull [] getTranslateArgs() {
        BlockPos pos = activeTarget != null ? activeTarget : data.resolveTarget(bot);
        return new Object[]{pos == null ? "?" : pos.toShortString()};
    }

    public static abstract class Advanced<D extends ModuleBlockPosData> extends BlockPlaceTask<D> {
        private Vec3 standTarget = null;

        public Advanced(NeoBotEntity bot, D data, double reachSqr) {
            super(bot, data, reachSqr);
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