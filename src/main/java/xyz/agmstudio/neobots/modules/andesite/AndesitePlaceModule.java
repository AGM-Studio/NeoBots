package xyz.agmstudio.neobots.modules.andesite;

import com.simibubi.create.AllBlocks;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.index.CNBItems;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleBlockPosData;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleTier;
import xyz.agmstudio.neobots.modules.abstracts.item.TargetedModuleItem;
import xyz.agmstudio.neobots.modules.abstracts.task.BlockPlaceTask;
import xyz.agmstudio.neobots.robos.NeoBotEntity;

import java.util.List;

public class AndesitePlaceModule extends TargetedModuleItem<AndesitePlaceModule.Data, AndesitePlaceModule.Task> {
    public static void getRecipe(DataGenContext<Item, AndesitePlaceModule> ctx, RegistrateRecipeProvider prov) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ctx.get())
                .pattern(" D ")
                .pattern("IBI")
                .pattern(" R ")
                .define('B', CNBItems.ANDESITE_MODULE_BASE)
                .define('D', AllBlocks.DEPLOYER)
                .define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_base", RegistrateRecipeProvider.has(CNBItems.ANDESITE_MODULE_BASE))
                .save(prov);
    }

    public AndesitePlaceModule(Properties props) {
        super("place", props, (bot, data) -> new Task(bot, data, 6.25), Data::new);
    }

    @Override public ModuleTier getTier() { return ModuleTier.ANDESITE; }
    @Override public BlockPos adjustBlockPos(@NotNull UseOnContext ctx, @NotNull BlockPos pos) {
        return pos.relative(ctx.getClickedFace());
    }

    public static class Task extends BlockPlaceTask<Data> {
        public Task(NeoBotEntity bot, Data data, double reachSqr) { super(bot, data, reachSqr); }
        @Override public String getType() { return "place"; }
    }
    @Override public int getHighlightColor() { return 0x55FF55; }

    public static class Data extends ModuleBlockPosData {
        protected Data(Level level, ItemStack stack) { super(level, stack); }
        @Override protected String getTranslateKey() { return "place"; }
        @Override public int getCooldown() { return 20; }
        @Override public void addTooltip(@NotNull List<Component> tooltip, @NotNull TooltipContext ctx, @NotNull TooltipFlag flags) {
            if (dynamic) tooltip.add(Component.translatable("module.create_neobots.abstract.dynamic_target").withStyle(ChatFormatting.LIGHT_PURPLE));
            else if (target != null) tooltip.add(Component.translatable("module.create_neobots.place.tooltip.target", target.toShortString()).withStyle(ChatFormatting.AQUA));
            else tooltip.add(Component.translatable("module.create_neobots.place.tooltip.no_target").withStyle(ChatFormatting.RED));
        }
    }
}