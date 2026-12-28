package xyz.agmstudio.neobots.modules.andesite;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.index.CNBItems;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleBlockPosData;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleTier;
import xyz.agmstudio.neobots.modules.abstracts.item.TargetedModuleItem;
import xyz.agmstudio.neobots.modules.abstracts.task.BlockBreakTask;
import xyz.agmstudio.neobots.robos.NeoBotEntity;

import java.util.List;

public class AndesiteBreakModule extends TargetedModuleItem<AndesiteBreakModule.Data, AndesiteBreakModule.Task> {
    public static void getRecipe(DataGenContext<Item, AndesiteBreakModule> ctx, RegistrateRecipeProvider prov) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ctx.get())
                .pattern(" P ")
                .pattern("IBI")
                .pattern(" R ")
                .define('B', CNBItems.ANDESITE_MODULE_BASE)
                .define('P', Items.IRON_PICKAXE)
                .define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_base", RegistrateRecipeProvider.has(CNBItems.ANDESITE_MODULE_BASE))
                .save(prov);
    }

    public AndesiteBreakModule(Properties props) {
        super("break", props, (bot, data) -> new Task(bot, data, 6.25, 0.75F), Data::new);
    }

    @Override public ModuleTier getTier() { return ModuleTier.ANDESITE; }
    @Override public int getHighlightColor() { return 0xFF5555; }

    public static class Task extends BlockBreakTask<Data> {
        public Task(NeoBotEntity bot, Data data, double reachSqr, float speed) {
            super(bot, data, reachSqr, speed);
        }
        @Override public String getType() { return "break"; }
    }

    public static class Data extends ModuleBlockPosData {
        protected Data(Level level, ItemStack stack) { super(level, stack); }
        @Override protected String getTranslateKey() { return "break"; }
        @Override public int getCooldown() { return 20; }
        @Override public void addTooltip(@NotNull List<Component> tooltip, @NotNull TooltipContext ctx, @NotNull TooltipFlag flags) {
            if (dynamic) tooltip.add(Component.translatable("module.create_neobots.abstract.dynamic_target").withStyle(ChatFormatting.LIGHT_PURPLE));
            else if (target != null) tooltip.add(Component.translatable("module.create_neobots.break.tooltip.target", target.toShortString()).withStyle(ChatFormatting.AQUA));
            else tooltip.add(Component.translatable("module.create_neobots.break.tooltip.no_target").withStyle(ChatFormatting.RED));
        }
    }
}