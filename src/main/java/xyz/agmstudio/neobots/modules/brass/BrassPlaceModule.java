package xyz.agmstudio.neobots.modules.brass;

import com.simibubi.create.AllBlocks;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.index.CNBItems;
import xyz.agmstudio.neobots.menus.PlaceModuleMenu;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleBlockPosData;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleTier;
import xyz.agmstudio.neobots.modules.abstracts.item.TargetedModuleItem;
import xyz.agmstudio.neobots.modules.abstracts.task.BlockPlaceTask;
import xyz.agmstudio.neobots.robos.NeoBotEntity;

import java.util.List;

public class BrassPlaceModule extends TargetedModuleItem<BrassPlaceModule.Data, BrassPlaceModule.Task> implements MenuProvider {
    public static void getRecipe(DataGenContext<Item, BrassPlaceModule> ctx, RegistrateRecipeProvider prov) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ctx.get())
                .pattern(" D ")
                .pattern("IBI")
                .pattern(" M ")
                .define('B', CNBItems.BRASS_MODULE_BASE)
                .define('M', CNBItems.ANDESITE_MOVE_TO_MODULE)
                .define('D', AllBlocks.DEPLOYER)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_base", RegistrateRecipeProvider.has(CNBItems.BRASS_MODULE_BASE))
                .save(prov);
    }

    public BrassPlaceModule(Properties props) {
        super("brass_place", props, (bot, data) -> new Task(bot, data, 9.0), Data::new, 2);
    }

    @Override public ModuleTier getTier() { return ModuleTier.BRASS; }
    @Override public BlockPos adjustBlockPos(@NotNull UseOnContext ctx, @NotNull BlockPos pos) {
        return pos.relative(ctx.getClickedFace());
    }
    @Override public @NotNull Component getDisplayName() { return Component.translatable("item.create_neobots.brass_place_module"); }
    @Override public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player player) {
        return PlaceModuleMenu.create(id, inv);
    }

    @Override public int getHighlightColor() { return 0x55FF55; }

    public static class Task extends BlockPlaceTask.Advanced<Data> {
        public Task(NeoBotEntity bot, Data data, double reachSqr) { super(bot, data, reachSqr); }
        @Override public String getType() { return "brass_place"; }
        @Override protected boolean shouldSkipIfUnavailable() { return data.getSkip(); }
        @Override protected boolean shouldSneakPlace() { return data.getSneak(); }
    }

    public static class Data extends ModuleBlockPosData {
        private boolean skip;
        private boolean sneak;

        protected Data(Level level, ItemStack stack) {
            super(level, stack);
            this.skip = !tag.contains("skip") || tag.getBoolean("skip");
            this.sneak = tag.getBoolean("sneak");
        }

        public boolean getSkip() { return skip; }
        public void setSkip(boolean skip) {
            this.skip = skip;
            tag.putBoolean("skip", skip);
        }

        public boolean getSneak() { return sneak; }
        public void setSneak(boolean sneak) {
            this.sneak = sneak;
            tag.putBoolean("sneak", sneak);
        }

        @Override protected String getTranslateKey() { return "brass_place"; }
        @Override public int getCooldown() { return 10; }
        @Override public void addTooltip(@NotNull List<Component> tooltip, @NotNull TooltipContext ctx, @NotNull TooltipFlag flags) {
            String trans = "module.create_neobots.brass_place.tooltip.";
            if (dynamic) tooltip.add(Component.translatable("module.create_neobots.abstract.dynamic_target").withStyle(ChatFormatting.LIGHT_PURPLE));
            else if (target != null) tooltip.add(Component.translatable(trans + "target", target.toShortString()).withStyle(ChatFormatting.AQUA));
            else tooltip.add(Component.translatable(trans + "no_target").withStyle(ChatFormatting.RED));
            tooltip.add(Component.translatable(trans + (skip ? "skip" : "wait")).withStyle(ChatFormatting.GRAY));
            if (sneak) tooltip.add(Component.translatable(trans + "sneak").withStyle(ChatFormatting.GRAY));
        }
    }
}