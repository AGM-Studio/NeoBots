package xyz.agmstudio.neobots.utils;

import com.simibubi.create.content.logistics.filter.FilterItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.agmstudio.neobots.robos.NeoBotEntity;
import xyz.agmstudio.neobots.robos.NeoIMainHanded;

import java.util.*;

@SuppressWarnings("BooleanMethodIsAlwaysInverted")
public interface NeoBotsHelper {
    static boolean matchesFilter(Level level, ItemStack stack, ItemStack filter) {
        if (filter.isEmpty()) return true;
        if (stack.isEmpty()) return false;

        Item filterItem = filter.getItem();
        if (filterItem instanceof FilterItem createFilter)
            return createFilter.makeStackWrapper(filter).test(level, stack);

        return FilterItem.testDirect(filter, stack, false);
    }

    Component STACKS_TERM = Component.translatable("gui_term.create_neobots.stacks");
    Component STACK_TERM = Component.translatable("gui_term.create_neobots.stack");
    static String leadingZeros(int number, int length) {
        return String.format("%0" + length + "d", number);
    }
    static Component countAsStacks(int count) {
        if (count < 64) return Component.literal(count + "");
        int s = count / 64;
        int r = count % 64;
        Component term = s > 1 ? STACKS_TERM : STACK_TERM;
        if (r > 0) return Component.literal(s + " ").append(term).append(" + " + r);
        return Component.literal(s + " ").append(term);
    }
    static @NotNull Component formatSeconds(int value) {
        if (value < 60) return Component.literal(value + "s");
        if (value < 3600) return Component.literal(value / 60 + ":" + leadingZeros(value % 60, 2));
        return Component.literal(value / 3600 + ":" + leadingZeros(value % 3600 / 60, 2) + ":" + leadingZeros(value % 60, 2));
    }

    static int moveItems(Level level, net.minecraft.world.Container from, IItemHandler to, ItemStack filter, int count) {
        return moveItems(level, new InvWrapper(from), to, filter, count);
    }
    static int moveItems(Level level, IItemHandler from, net.minecraft.world.Container to, ItemStack filter, int count) {
        return moveItems(level, from, new InvWrapper(to), filter, count);
    }
    static int moveItems(Level level, net.minecraft.world.Container from, net.minecraft.world.Container to, ItemStack filter, int count) {
        return moveItems(level, new InvWrapper(from), new InvWrapper(to), filter, count);
    }
    static int moveItems(Level level, IItemHandler from, IItemHandler to, ItemStack filter, int count) {
        if (count <= 0) return 0;
        int moved = 0;

        for (int i = 0; i < from.getSlots() && moved < count; i++) {
            ItemStack stackInSlot = from.getStackInSlot(i);
            if (stackInSlot.isEmpty()) continue;
            if (!NeoBotsHelper.matchesFilter(level, stackInSlot, filter)) continue;

            int extractAmount = Math.min(stackInSlot.getCount(), count - moved);

            ItemStack extracted = from.extractItem(i, extractAmount, false);
            if (extracted.isEmpty()) continue;

            ItemStack remainder = ItemHandlerHelper.insertItem(to, extracted, false);

            int inserted = extracted.getCount() - remainder.getCount();
            moved += inserted;

            if (!remainder.isEmpty()) from.insertItem(i, remainder, false);
        }

        return moved;
    }

    static Vec3 findStandPos(Level level, BlockPos target, Direction preferredSide, BlockPos botPos) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        // Check preferred horizontal side first, then all 4 horizontal sides, then up
        Direction[] order = preferredSide.getAxis().isHorizontal()
                ? new Direction[]{preferredSide, preferredSide.getClockWise(), preferredSide.getCounterClockWise(), preferredSide.getOpposite(), Direction.UP}
                : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP};

        for (Direction dir : order) {
            BlockPos candidate = target.relative(dir);
            if (!isStandable(level, candidate)) continue;
            double dist = candidate.distSqr(botPos);
            if (dir == preferredSide) dist -= 2.0; // Slight preference for clicked face
            if (dist < bestDist) {
                bestDist = dist;
                best = candidate;
            }
        }

        if (best == null) best = target.relative(preferredSide);
        VoxelShape shape = level.getBlockState(best).getCollisionShape(level, best);
        double height = shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y);
        return new Vec3(best.getX() + 0.5, best.getY() + height, best.getZ() + 0.5);
    }

    static boolean isStandable(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    static void tossItem(NeoBotEntity bot, ItemStack stack, @Nullable BlockPos targetPos) {
        if (stack.isEmpty() || bot.level().isClientSide) return;
        Level level = bot.level();

        Vec3 dir, dest;
        if (targetPos != null) {
            VoxelShape shape = level.getBlockState(targetPos).getCollisionShape(level, targetPos);
            double topY = shape.isEmpty() ? 0.25 : shape.max(Direction.Axis.Y);
            dest = new Vec3(targetPos.getX() + 0.5, targetPos.getY() + topY + 0.15, targetPos.getZ() + 0.5);
            Vec3 horiz = new Vec3(dest.x - bot.getX(), 0, dest.z - bot.getZ());
            dir = horiz.lengthSqr() > 1e-4 ? horiz.normalize() : Vec3.directionFromRotation(0, bot.getYRot());
        } else {
            dir = Vec3.directionFromRotation(0, bot.getYRot()).normalize();
            BlockPos frontPos = bot.blockPosition().relative(bot.getDirection());
            VoxelShape shape = level.getBlockState(frontPos).getCollisionShape(level, frontPos);
            double topY = shape.isEmpty() ? 0.25 : shape.max(Direction.Axis.Y);
            dest = new Vec3(frontPos.getX() + 0.5, frontPos.getY() + topY + 0.15, frontPos.getZ() + 0.5);
        }

        Vec3 spawn = new Vec3(bot.getX() + dir.x * 0.35, bot.getY() + bot.getBbHeight() * 0.65, bot.getZ() + dir.z * 0.35);
        double vx = (dest.x - spawn.x) / 8.0;
        double vz = (dest.z - spawn.z) / 8.0;
        double vy = Math.max(0.10, (dest.y - spawn.y) / 8.0 + 0.14);

        ItemEntity item = new ItemEntity(level, spawn.x, spawn.y, spawn.z, stack);
        item.setDeltaMovement(vx, vy, vz);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    final class Container {
        private static final Map<GlobalPos, Set<UUID>> OPEN_CONTAINERS = new HashMap<>();

        public static void open(@NotNull NeoBotEntity bot, BlockPos pos) {
            if (!(bot.level() instanceof ServerLevel level)) return;
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof ChestBlockEntity) && !(be instanceof BarrelBlockEntity)) return;

            GlobalPos key = GlobalPos.of(level.dimension(), pos.immutable());
            Set<UUID> bots = OPEN_CONTAINERS.computeIfAbsent(key, k -> new HashSet<>());
            boolean firstBot = bots.add(bot.getUUID()) && bots.size() == 1;

            BlockState state = level.getBlockState(pos);
            float pitch = level.random.nextFloat() * 0.1F + 0.9F;

            if (be instanceof ChestBlockEntity) {
                int realPlayers = ChestBlockEntity.getOpenCount(level, pos);
                if (firstBot && realPlayers == 0)
                    level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F, pitch);
                level.blockEvent(pos, state.getBlock(), 1, Math.max(1, realPlayers + bots.size()));
            } else if (state.hasProperty(BarrelBlock.OPEN) && !state.getValue(BarrelBlock.OPEN)) {
                level.setBlock(pos, state.setValue(BarrelBlock.OPEN, true), 3);
                level.playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.5F, pitch);
            }

            if (bot instanceof NeoIMainHanded handed) handed.triggerInteractAnimation();
        }

        public static void keepOpen(@NotNull NeoBotEntity bot, BlockPos pos) {
            if (!(bot.level() instanceof ServerLevel level)) return;
            GlobalPos key = GlobalPos.of(level.dimension(), pos);
            Set<UUID> bots = OPEN_CONTAINERS.get(key);
            if (bots == null || !bots.contains(bot.getUUID())) return;

            BlockEntity be = level.getBlockEntity(pos);
            BlockState state = level.getBlockState(pos);
            if (be instanceof ChestBlockEntity) {
                int realPlayers = ChestBlockEntity.getOpenCount(level, pos);
                level.blockEvent(pos, state.getBlock(), 1, Math.max(1, realPlayers + bots.size()));
            } else if (be instanceof BarrelBlockEntity) {
                if (state.hasProperty(BarrelBlock.OPEN) && !state.getValue(BarrelBlock.OPEN))
                    level.setBlock(pos, state.setValue(BarrelBlock.OPEN, true), 3);
            }
        }

        public static void close(NeoBotEntity bot, BlockPos pos) {
            if (!(bot.level() instanceof ServerLevel level)) return;
            GlobalPos key = GlobalPos.of(level.dimension(), pos);
            Set<UUID> bots = OPEN_CONTAINERS.get(key);
            if (bots == null || !bots.remove(bot.getUUID())) return;
            if (!bots.isEmpty()) return;
            OPEN_CONTAINERS.remove(key);

            BlockEntity be = level.getBlockEntity(pos);
            BlockState state = level.getBlockState(pos);
            float pitch = level.random.nextFloat() * 0.1F + 0.9F;
            if (be instanceof ChestBlockEntity) {
                int realPlayers = ChestBlockEntity.getOpenCount(level, pos);
                level.blockEvent(pos, state.getBlock(), 1, realPlayers);
                if (realPlayers == 0) level.playSound(null, pos, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.5F, pitch);
            } else if (be instanceof BarrelBlockEntity barrel) {
                boolean playerHasOpen = !level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(5.0),
                        p -> p.containerMenu instanceof ChestMenu menu && menu.getContainer() == barrel).isEmpty();
                if (!playerHasOpen && state.hasProperty(BarrelBlock.OPEN) && state.getValue(BarrelBlock.OPEN)) {
                    level.setBlock(pos, state.setValue(BarrelBlock.OPEN, false), 3);
                    level.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.5F, pitch);
                }
            }
        }
    }
}