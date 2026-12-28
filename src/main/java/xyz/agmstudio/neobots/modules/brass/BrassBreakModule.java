package xyz.agmstudio.neobots.modules.brass;

import com.simibubi.create.content.logistics.filter.FilterItem;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.index.CNBItems;
import xyz.agmstudio.neobots.menus.BreakModuleMenu;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleBlockPosData;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleTier;
import xyz.agmstudio.neobots.modules.abstracts.item.TargetedModuleItem;
import xyz.agmstudio.neobots.modules.abstracts.task.BlockBreakTask;
import xyz.agmstudio.neobots.robos.NeoBotEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class BrassBreakModule extends TargetedModuleItem<BrassBreakModule.Data, BrassBreakModule.Task> implements MenuProvider {
    public static void getRecipe(DataGenContext<Item, BrassBreakModule> ctx, RegistrateRecipeProvider prov) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ctx.get())
                .pattern(" P ")
                .pattern("IBI")
                .pattern(" M ")
                .define('B', CNBItems.BRASS_MODULE_BASE)
                .define('M', CNBItems.ANDESITE_MOVE_TO_MODULE)
                .define('P', Items.IRON_PICKAXE)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_base", RegistrateRecipeProvider.has(CNBItems.BRASS_MODULE_BASE))
                .save(prov);
    }

    public BrassBreakModule(Properties props) {
        super("brass_break", props, (bot, data) -> new Task(bot, data, 9.0, 1.25F), Data::new, 2);
    }

    @Override public ModuleTier getTier() { return ModuleTier.BRASS; }
    @Override public @NotNull Component getDisplayName() { return Component.translatable("item.create_neobots.brass_break_module"); }
    @Override public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player player) {
        return BreakModuleMenu.create(id, inv);
    }

    @Override public int getHighlightColor() { return 0xFF5555; }

    public static class Task extends BlockBreakTask.Advanced<Data> {
        public Task(NeoBotEntity bot, Data data, double reachSqr, float speed) {
            super(bot, data, reachSqr, speed);
        }
        @Override public String getType() { return "brass_break"; }
        @Override protected boolean shouldSkipIfNotMatched() { return data.getSkip(); }
        @Override protected boolean shouldPickupDrops() { return data.getPickup(); }
        @Override protected ItemStack getBlockFilter() { return data.getFilter(); }
    }

    public static class Data extends ModuleBlockPosData {
        private boolean skip;
        private boolean pickup;
        private ItemStack filter = ItemStack.EMPTY;

        protected Data(Level level, ItemStack stack) {
            super(level, stack);
            this.pickup = tag.getBoolean("pickup");
            this.skip = !tag.contains("skip") || tag.getBoolean("skip");
            if (tag.contains("filter"))
                this.filter = ItemStack.parseOptional(level.registryAccess(), tag.getCompound("filter"));
        }

        public boolean getSkip() { return skip; }
        public void setSkip(boolean skip) {
            this.skip = skip;
            tag.putBoolean("skip", skip);
        }

        public boolean getPickup() { return pickup; }
        public void setPickup(boolean pickup) {
            this.pickup = pickup;
            tag.putBoolean("pickup", pickup);
        }

        public ItemStack getFilter() { return filter; }
        public void setFilter(@Nullable ItemStack filter) {
            this.filter = filter != null ? filter : ItemStack.EMPTY;
            if (this.filter.isEmpty()) tag.remove("filter");
            else tag.put("filter", this.filter.save(level.registryAccess()));
        }

        @Override protected String getTranslateKey() { return "brass_break"; }
        @Override public int getCooldown() { return 10; }

        @Override public void addTooltip(@NotNull List<Component> tooltip, @NotNull TooltipContext ctx, @NotNull TooltipFlag flags) {
            String trans = "module.create_neobots.brass_break.tooltip.";
            if (dynamic) tooltip.add(Component.translatable("module.create_neobots.abstract.dynamic_target").withStyle(ChatFormatting.LIGHT_PURPLE));
            else if (target != null) tooltip.add(Component.translatable(trans + "target", target.toShortString()).withStyle(ChatFormatting.AQUA));
            else tooltip.add(Component.translatable(trans + "no_target").withStyle(ChatFormatting.RED));

            tooltip.add(Component.translatable(trans + (skip ? "skip" : "wait")).withStyle(ChatFormatting.GRAY));
            if (pickup) tooltip.add(Component.translatable(trans + "pickup").withStyle(ChatFormatting.GRAY));
            if (!filter.isEmpty()) {
                tooltip.add(Component.translatable(trans + "filter").withStyle(ChatFormatting.GRAY)
                        .append(filter.getHoverName().copy().withStyle(ChatFormatting.YELLOW)));
                if (filter.getItem() instanceof FilterItem filterItem) {
                    List<Component> filterTooltip = new ArrayList<>();
                    filterItem.appendHoverText(filter, ctx, filterTooltip, flags);
                    if (!filterTooltip.isEmpty()) filterTooltip.removeFirst();
                    for (Component line : filterTooltip) tooltip.add(Component.literal("  ").append(line.copy()));
                }
            }
        }
    }
}