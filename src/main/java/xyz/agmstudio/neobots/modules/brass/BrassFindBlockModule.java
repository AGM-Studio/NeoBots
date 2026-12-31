package xyz.agmstudio.neobots.modules.brass;

import com.simibubi.create.content.logistics.filter.FilterItem;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.agmstudio.neobots.index.CNBItems;
import xyz.agmstudio.neobots.menus.FindBlockMenu;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleData;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleItem;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleTier;
import xyz.agmstudio.neobots.modules.abstracts.task.ModuleTask;
import xyz.agmstudio.neobots.robos.NeoBotCrash;
import xyz.agmstudio.neobots.robos.NeoBotEntity;
import xyz.agmstudio.neobots.robos.NeoIMemory;
import xyz.agmstudio.neobots.robos.roller.NeoBotRollerEntity;
import xyz.agmstudio.neobots.utils.NeoBotsHelper;

import java.util.ArrayList;
import java.util.List;

public class BrassFindBlockModule extends ModuleItem<BrassFindBlockModule.Data, BrassFindBlockModule.Task> implements MenuProvider {
    public static void getRecipe(DataGenContext<Item, BrassFindBlockModule> ctx, RegistrateRecipeProvider prov) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ctx.get())
                .pattern(" S ")
                .pattern("IBI")
                .pattern(" R ")
                .define('B', CNBItems.BRASS_MODULE_BASE)
                .define('S', Items.SPYGLASS)
                .define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_base", RegistrateRecipeProvider.has(CNBItems.BRASS_MODULE_BASE))
                .save(prov);
    }

    public BrassFindBlockModule(Properties props) {
        super("brass_find_block", props, Task::new, Data::new);
    }

    @Override public ModuleTier getTier() { return ModuleTier.BRASS; }
    @Override public @NotNull Component getDisplayName() { return Component.translatable("item.create_neobots.brass_find_block_module"); }
    @Override public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player player) {
        return FindBlockMenu.create(id, inv);
    }

    public static class Task extends ModuleTask<Data> {
        private static final int RING_DELAY_TICKS  = 15; // 0.75s per ring (12t spin + 3t pause)
        private static final int SHRUG_TICKS       = 26; // Covers the full 1.2s (24t) shrug animation
        private static final int RETRY_DELAY_TICKS = 50; // Extra 2.5s cooldown before retrying in Wait mode

        private enum Phase { SCANNING, SHRUGGING, WAITING_RETRY }

        private Phase phase = Phase.SCANNING;
        private int currentRadius = 0;
        private int phaseTicks = 0;
        private boolean done = false;
        private BlockPos foundPos = null;

        public Task(NeoBotEntity bot, Data data) { super(bot, data); }

        @Override public String getType() { return "brass_find_block"; }

        private void setSearching(boolean searching) {
            if (bot instanceof NeoBotRollerEntity roller) roller.setSearching(searching);
        }

        @Override public void onStart() {
            if (!(bot instanceof NeoIMemory)) throw NeoBotCrash.TARGET_INACCESSIBLE;
            setSearching(true);
        }

        @Override public void onStop() { setSearching(false); }
        @Override public void onFinish() { setSearching(false); }
        @Override public boolean isDone() { return done; }

        @Override public void tick() {
            if (done || !(bot.level() instanceof ServerLevel level) || !(bot instanceof NeoIMemory memory)) return;

            if (phaseTicks > 0) {
                phaseTicks--;
                return;
            }

            if (phase == Phase.SHRUGGING) {
                setSearching(false);
                if (data.getSkip()) {
                    done = true;
                } else {
                    phase = Phase.WAITING_RETRY;
                    phaseTicks = RETRY_DELAY_TICKS;
                }
                return;
            }

            if (phase == Phase.WAITING_RETRY) {
                currentRadius = 0;
                phase = Phase.SCANNING;
                setSearching(true);
                return;
            }

            // Phase.SCANNING
            BlockPos center = bot.blockPosition();
            BlockPos match = scanRing(level, center, currentRadius);

            if (match != null) {
                foundPos = match;
                memory.setMemoryPos(match, Direction.UP);
                setSearching(false);
                done = true;
                return;
            }

            currentRadius++;
            if (currentRadius > bot.getSearchRadius()) {
                memory.setMemoryPos(null, Direction.UP);
                if (bot instanceof NeoBotRollerEntity roller) roller.triggerShrug();
                phase = Phase.SHRUGGING;
                phaseTicks = SHRUG_TICKS;
            } else {
                if (bot instanceof NeoBotRollerEntity roller) roller.triggerSearchSpin();
                phaseTicks = RING_DELAY_TICKS;
            }
        }
        private @Nullable BlockPos scanRing(ServerLevel level, BlockPos center, int r) {
            int cx = center.getX();
            int cy = center.getY();
            int cz = center.getZ();
            int minY = cy + bot.getSearchMinY();
            int maxY = cy + bot.getSearchMaxY();

            if (r == 0) return scanColumn(level, center, cx, cz, minY, maxY);

            BlockPos best = null;
            double bestScore = Double.MAX_VALUE;

            // North & South edges of ring r
            for (int dx = -r; dx <= r; dx++) {
                best = pickBest(center, best, scanColumn(level, center, cx + dx, cz - r, minY, maxY));
                best = pickBest(center, best, scanColumn(level, center, cx + dx, cz + r, minY, maxY));
            }
            // West & East edges (excluding corners)
            for (int dz = -r + 1; dz <= r - 1; dz++) {
                best = pickBest(center, best, scanColumn(level, center, cx - r, cz + dz, minY, maxY));
                best = pickBest(center, best, scanColumn(level, center, cx + r, cz + dz, minY, maxY));
            }
            return best;
        }

        private @Nullable BlockPos scanColumn(ServerLevel level, BlockPos center, int x, int z, int minY, int maxY) {
            int order = data.getOrder();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

            if (order == 1) { // Highest Y first
                for (int y = maxY; y >= minY; y--) {
                    cursor.set(x, y, z);
                    if (matchesBlock(level, cursor)) return cursor.immutable();
                }
                return null;
            }
            if (order == 2) { // Lowest Y first
                for (int y = minY; y <= maxY; y++) {
                    cursor.set(x, y, z);
                    if (matchesBlock(level, cursor)) return cursor.immutable();
                }
                return null;
            }

            // Closest (order == 0)
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (int y = minY; y <= maxY; y++) {
                cursor.set(x, y, z);
                if (matchesBlock(level, cursor)) {
                    double d = cursor.distSqr(center);
                    if (d < bestDist) {
                        bestDist = d;
                        best = cursor.immutable();
                    }
                }
            }
            return best;
        }

        private @Nullable BlockPos pickBest(BlockPos center, @Nullable BlockPos current, @Nullable BlockPos candidate) {
            if (candidate == null) return current;
            if (current == null) return candidate;
            int order = data.getOrder();
            if (order == 1) {
                if (candidate.getY() != current.getY()) return candidate.getY() > current.getY() ? candidate : current;
            } else if (order == 2) {
                if (candidate.getY() != current.getY()) return candidate.getY() < current.getY() ? candidate : current;
            }
            return candidate.distSqr(center) < current.distSqr(center) ? candidate : current;
        }

        private boolean matchesBlock(ServerLevel level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) return false;
            ItemStack filter = data.getFilter();
            if (filter.isEmpty()) return true;
            Item blockItem = state.getBlock().asItem();
            if (blockItem == Items.AIR) return false;
            return NeoBotsHelper.matchesFilter(level, new ItemStack(blockItem), filter);
        }

        @Override protected @NotNull Component getOnGoingStatus() {
            if (phase == Phase.SHRUGGING)
                return Component.translatable("module.create_neobots.brass_find_block.status.not_found").withStyle(getStatusStyle());
            if (phase == Phase.WAITING_RETRY)
                return Component.translatable("module.create_neobots.brass_find_block.status.waiting").withStyle(getStatusStyle());
            return super.getOnGoingStatus();
        }
        @Override protected Object @NotNull [] getTranslateArgs() {
            if (foundPos != null) return new Object[]{foundPos.toShortString()};
            int shown = Math.min(currentRadius, bot.getSearchRadius()) * 2 + 1;
            return new Object[]{shown, shown};
        }
    }

    public static class Data extends ModuleData {
        private int order; // 0 = Closest, 1 = Highest Y, 2 = Lowest Y
        private boolean skip;
        private ItemStack filter = ItemStack.EMPTY;

        protected Data(Level level, ItemStack stack) {
            super(level, stack);
            this.order = Mth.clamp(tag.getInt("order"), 0, 2);
            this.skip = !tag.contains("skip") || tag.getBoolean("skip");
            if (tag.contains("filter"))
                this.filter = ItemStack.parseOptional(level.registryAccess(), tag.getCompound("filter"));
        }

        public int getOrder() { return order; }
        public void setOrder(int order) {
            this.order = Mth.clamp(order, 0, 2);
            tag.putInt("order", this.order);
        }

        public boolean getSkip() { return skip; }
        public void setSkip(boolean skip) {
            this.skip = skip;
            tag.putBoolean("skip", skip);
        }

        public ItemStack getFilter() { return filter; }
        public void setFilter(@Nullable ItemStack filter) {
            this.filter = filter != null ? filter : ItemStack.EMPTY;
            if (this.filter.isEmpty()) tag.remove("filter");
            else tag.put("filter", this.filter.save(level.registryAccess()));
        }

        @Override protected String getTranslateKey() { return "brass_find_block"; }
        @Override public int getCooldown() { return 15; }

        @Override public void addTooltip(@NotNull List<Component> tooltip, @NotNull TooltipContext ctx, @NotNull TooltipFlag flags) {
            String trans = "module.create_neobots.brass_find_block.tooltip.";
            tooltip.add(Component.translatable(trans + "order." + order).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable(trans + (skip ? "skip" : "wait")).withStyle(ChatFormatting.GRAY));
            if (!filter.isEmpty()) {
                tooltip.add(Component.translatable(trans + "filter").withStyle(ChatFormatting.GRAY)
                        .append(filter.getHoverName().copy().withStyle(ChatFormatting.YELLOW)));
                if (filter.getItem() instanceof FilterItem filterItem) {
                    List<Component> filterTooltip = new ArrayList<>();
                    filterItem.appendHoverText(filter, ctx, filterTooltip, flags);
                    if (!filterTooltip.isEmpty()) filterTooltip.removeFirst();
                    for (Component line : filterTooltip) tooltip.add(Component.literal("  ").append(line.copy()));
                }
            } else {
                tooltip.add(Component.translatable(trans + "no_filter").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }
}