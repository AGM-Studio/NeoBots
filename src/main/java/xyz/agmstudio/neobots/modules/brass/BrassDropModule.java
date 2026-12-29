package xyz.agmstudio.neobots.modules.brass;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.index.CNBItems;
import xyz.agmstudio.neobots.menus.DropModuleMenu;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleTransferData;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleTier;
import xyz.agmstudio.neobots.modules.abstracts.item.TargetedModuleItem;
import xyz.agmstudio.neobots.modules.abstracts.task.ModuleTask;
import xyz.agmstudio.neobots.robos.NeoBotCrash;
import xyz.agmstudio.neobots.robos.NeoBotEntity;
import xyz.agmstudio.neobots.robos.NeoIMainHanded;
import xyz.agmstudio.neobots.utils.NeoBotsHelper;

import java.util.List;

public class BrassDropModule extends TargetedModuleItem<BrassDropModule.Data, BrassDropModule.Task> implements MenuProvider {
    public static void getRecipe(DataGenContext<Item, BrassDropModule> ctx, RegistrateRecipeProvider prov) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ctx.get())
                .pattern(" R ")
                .pattern("IBI")
                .pattern("MD ")
                .define('B', CNBItems.BRASS_MODULE_BASE)
                .define('M', CNBItems.ANDESITE_MOVE_TO_MODULE)
                .define('D', Items.DROPPER)
                .define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_base", RegistrateRecipeProvider.has(CNBItems.BRASS_MODULE_BASE))
                .save(prov);
    }

    public BrassDropModule(Properties props) {
        super("brass_drop", props, Task::new, Data::new, 2);
    }

    @Override public ModuleTier getTier() { return ModuleTier.BRASS; }
    @Override public @NotNull Component getDisplayName() { return Component.translatable("item.create_neobots.brass_drop_module"); }
    @Override public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player player) {
        return DropModuleMenu.create(id, inv);
    }

    public static class Task extends ModuleTask<Data> {
        private Vec3 moveTarget = null;
        private BlockPos resolvedPos = null;
        private int dropped = 0;
        private boolean skipped = false;
        private int tick = 0;

        public Task(NeoBotEntity bot, Data data) { super(bot, data); }

        @Override public String getType() { return "brass_drop"; }

        @Override public void load(@NotNull CompoundTag tag) {
            this.dropped = tag.getInt("dropped");
            this.tick = tag.getInt("tick");
        }
        @Override public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("dropped", dropped);
            tag.putInt("tick", tick);
            return tag;
        }

        @Override public void onStart() {
            resolvedPos = data.resolveTarget(bot);
            if (data.isDynamic() && resolvedPos == null) throw NeoBotCrash.TARGET_INACCESSIBLE;

            if (resolvedPos != null) {
                if (!data.isSameDimension(bot.level().dimension())) throw NeoBotCrash.TARGET_INACCESSIBLE;

                double distSqr = resolvedPos.distSqr(bot.blockPosition());
                // Only move if not already 1-2 blocks away (or if standing directly on the target)
                if (distSqr > 5.0 || resolvedPos.equals(bot.blockPosition())) {
                    moveTarget = NeoBotsHelper.findStandPos(bot.level(), resolvedPos, data.resolveSide(bot), bot.blockPosition());
                    if (bot.position().distanceTo(moveTarget) > 0.05) {
                        bot.getNavigation().moveTo(moveTarget.x, moveTarget.y, moveTarget.z, 0, 1.0);
                    }
                }
            }
        }

        @Override public void onStop() { bot.getNavigation().stop(); }
        @Override public void onFinish() {}
        @Override public boolean isDone() { return skipped || dropped >= data.getCount(); }

        @Override public void tick() {
            Level level = bot.level();
            if (level.isClientSide || isDone()) return;

            if (moveTarget != null) {
                if (!bot.getNavigation().isDone()) return;
                Vec3 delta = moveTarget.subtract(bot.position());
                if (delta.lengthSqr() >= 0.04) {
                    double speed = bot.getAttributeValue(Attributes.MOVEMENT_SPEED) / 2.0;
                    double maxStep = Math.min(speed, Math.sqrt(delta.lengthSqr()));
                    Vec3 motion = delta.normalize().scale(maxStep);
                    bot.setDeltaMovement(motion.x, bot.getDeltaMovement().y, motion.z);
                    return;
                }
                bot.setDeltaMovement(Vec3.ZERO);
            }

            if (resolvedPos != null) {
                bot.lookAt(EntityAnchorArgument.Anchor.EYES, resolvedPos.getCenter());
            }

            if (tick++ < 4) return;
            tick = 0;

            IItemHandler inv = new InvWrapper(bot.getInventory());
            int startSlot = 0;
            int endSlot = bot.getInventoryCapacity();
            if (data.isHandOnly() && bot instanceof NeoIMainHanded handed) {
                startSlot = handed.getMainHand();
                endSlot = startSlot + 1;
            }

            ItemStack droppedStack = ItemStack.EMPTY;
            for (int i = startSlot; i < endSlot; i++) {
                ItemStack inSlot = inv.getStackInSlot(i);
                if (inSlot.isEmpty() || !NeoBotsHelper.matchesFilter(level, inSlot, data.getFilter())) continue;
                droppedStack = inv.extractItem(i, Math.min(inSlot.getCount(), data.getCount() - dropped), false);
                if (!droppedStack.isEmpty()) break;
            }

            if (!droppedStack.isEmpty()) {
                NeoBotsHelper.tossItem(bot, droppedStack, resolvedPos);
                if (bot instanceof NeoIMainHanded handed) handed.triggerInteractAnimation();
                dropped += droppedStack.getCount();
                setDirty();
            } else {
                skipped = data.getSkip();
            }
        }

        @Override protected @NotNull Component getOnGoingStatus() {
            if (moveTarget != null && !bot.getNavigation().isDone() && resolvedPos != null)
                return Component.translatable("module.create_neobots.brass_drop.status.on_the_way",
                        resolvedPos.toShortString()).withStyle(getStatusStyle());
            return super.getOnGoingStatus();
        }
        @Override protected Object @NotNull [] getTranslateArgs() { return new Object[]{dropped, data.getCount()}; }
    }

    public static class Data extends ModuleTransferData {
        private boolean handOnly;
        public Data(Level level, ItemStack stack) {
            super(level, stack);
            this.handOnly = tag.getBoolean("hand_only");
        }
        public boolean isHandOnly() { return handOnly; }
        public void setHandOnly(boolean handOnly) {
            this.handOnly = handOnly;
            tag.putBoolean("hand_only", handOnly);
        }
        @Override protected String getTranslateKey() { return "brass_drop"; }
        @Override public int getCooldown() { return 10; }
        @Override public void addTooltip(@NotNull List<Component> tooltip, @NotNull TooltipContext ctx, @NotNull TooltipFlag flags) {
            super.addTooltip(tooltip, ctx, flags);
            tooltip.add(Component.translatable("module.create_neobots.brass_drop.tooltip." + (handOnly ? "hand_only" : "whole_inv"))
                    .withStyle(ChatFormatting.GRAY));
        }

        @Override public boolean isTargetOptional() { return true; }
    }
}