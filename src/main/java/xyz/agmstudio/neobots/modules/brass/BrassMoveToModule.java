package xyz.agmstudio.neobots.modules.brass;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllSoundEvents;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.index.CNBItems;
import xyz.agmstudio.neobots.menus.MoveToMenu;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleBlockPosData;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleTier;
import xyz.agmstudio.neobots.modules.abstracts.item.TargetedModuleItem;
import xyz.agmstudio.neobots.modules.abstracts.task.ModuleTask;
import xyz.agmstudio.neobots.robos.NeoBotCrash;
import xyz.agmstudio.neobots.robos.NeoBotEntity;
import xyz.agmstudio.neobots.utils.NeoBotsHelper;

import java.util.List;

public class BrassMoveToModule extends TargetedModuleItem<BrassMoveToModule.Data, BrassMoveToModule.Task> implements MenuProvider {
    public static void getRecipe(DataGenContext<Item, BrassMoveToModule> ctx, RegistrateRecipeProvider prov) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ctx.get())
                .pattern("AAA")
                .pattern("MBM")
                .pattern(" C ")
                .define('B', CNBItems.BRASS_MODULE_BASE)
                .define('M', CNBItems.ANDESITE_MOVE_TO_MODULE)
                .define('A', AllItems.BRASS_INGOT)
                .define('C', AllBlocks.COGWHEEL)
                .unlockedBy("has_base", RegistrateRecipeProvider.has(CNBItems.BRASS_MODULE_BASE))
                .save(prov);
    }

    public BrassMoveToModule(Properties props) {
        super("brass_move_to", props, Task::new, Data::new, 2);
    }

    @Override public ModuleTier getTier() { return ModuleTier.BRASS; }
    @Override public int getHighlightColor() { return 0x66B2FF; }
    @Override public @NotNull Component getDisplayName() { return Component.translatable("item.create_neobots.brass_move_to_module"); }
    @Override public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player player) {
        return MoveToMenu.create(id, inv);
    }

    public static class Task extends ModuleTask<Data> {
        private BlockPos activeTarget = null;
        private Vec3 standTarget = null;

        public Task(NeoBotEntity bot, Data data) { super(bot, data); }

        @Override public String getType() { return "brass_move_to"; }

        @Override public void onStart() {
            activeTarget = data.resolveTarget(bot);
            if (activeTarget == null || !data.isSameDimension(bot.level().dimension()))
                throw NeoBotCrash.TARGET_INACCESSIBLE;

            int dist = data.getDistance();
            Level level = bot.level();
            if (dist == 0) {
                VoxelShape shape = level.getBlockState(activeTarget).getCollisionShape(level, activeTarget);
                double height = shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y);
                standTarget = new Vec3(activeTarget.getX() + 0.5, activeTarget.getY() + height, activeTarget.getZ() + 0.5);
            } else {
                standTarget = NeoBotsHelper.findStandPos(level, activeTarget, data.resolveSide(bot), bot.blockPosition());
            }

            if (bot.position().distanceTo(standTarget) > 0.02) {
                bot.getNavigation().moveTo(standTarget.x, standTarget.y, standTarget.z, 0, 1.0);
            }
        }

        @Override public void onStop() { bot.getNavigation().stop(); }

        @Override public void onFinish() {
            bot.getNavigation().stop();
            bot.level().playSound(null, bot.blockPosition(), AllSoundEvents.STEAM.getMainEventHolder().value(), SoundSource.NEUTRAL);
        }

        @Override public boolean isDone() {
            if (activeTarget == null || standTarget == null) return true;
            int dist = data.getDistance();
            if (dist == 0) return bot.position().distanceToSqr(standTarget) < 0.02;
            double maxDist = dist + 0.5;
            return !bot.blockPosition().equals(activeTarget)
                    && bot.position().distanceToSqr(activeTarget.getCenter()) <= maxDist * maxDist;
        }

        @Override public void tick() {
            if (standTarget == null || isDone()) return;
            if (!bot.getNavigation().isDone()) return;

            Vec3 delta = standTarget.subtract(bot.position());
            if (delta.lengthSqr() < 0.02) {
                bot.setDeltaMovement(Vec3.ZERO);
                return;
            }
            double speed = bot.getAttributeValue(Attributes.MOVEMENT_SPEED) / 2.0;
            double maxStep = Math.min(speed, Math.sqrt(delta.lengthSqr()));
            Vec3 motion = delta.normalize().scale(maxStep);
            bot.setDeltaMovement(motion.x, bot.getDeltaMovement().y, motion.z);
        }

        @Override protected Object @NotNull [] getTranslateArgs() {
            BlockPos pos = activeTarget != null ? activeTarget : data.resolveTarget(bot);
            return new Object[]{pos == null ? "?" : pos.toShortString()};
        }
    }

    public static class Data extends ModuleBlockPosData {
        private int distance; // 0 = exact block, 1..3 = stop nearby

        protected Data(Level level, ItemStack stack) {
            super(level, stack);
            this.distance = Mth.clamp(tag.getInt("distance"), 0, 3);
        }

        public int getDistance() { return distance; }
        public void setDistance(int distance) {
            this.distance = Mth.clamp(distance, 0, 3);
            tag.putInt("distance", this.distance);
        }

        @Override protected String getTranslateKey() { return "brass_move_to"; }
        @Override public int getCooldown() { return 10; }

        @Override public void addTooltip(@NotNull List<Component> tooltip, @NotNull TooltipContext ctx, @NotNull TooltipFlag flags) {
            String trans = "module.create_neobots.brass_move_to.tooltip.";
            if (dynamic) tooltip.add(Component.translatable("module.create_neobots.abstract.dynamic_target").withStyle(ChatFormatting.LIGHT_PURPLE));
            else if (target != null) tooltip.add(Component.translatable(trans + "target", target.toShortString()).withStyle(ChatFormatting.AQUA));
            else tooltip.add(Component.translatable(trans + "no_target").withStyle(ChatFormatting.RED));
            tooltip.add(Component.translatable(trans + "distance", distance).withStyle(ChatFormatting.GRAY));
        }
    }
}