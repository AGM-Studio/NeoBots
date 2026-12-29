package xyz.agmstudio.neobots.modules.andesite;

import com.simibubi.create.AllBlocks;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.network.chat.Component;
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
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.index.CNBItems;
import xyz.agmstudio.neobots.menus.SwitchSlotMenu;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleData;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleItem;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleTier;
import xyz.agmstudio.neobots.modules.abstracts.task.ModuleTask;
import xyz.agmstudio.neobots.robos.NeoBotCrash;
import xyz.agmstudio.neobots.robos.NeoBotEntity;
import xyz.agmstudio.neobots.robos.NeoIMainHanded;

import java.util.List;

public class AndesiteSwitchSlotModule extends ModuleItem<AndesiteSwitchSlotModule.Data, AndesiteSwitchSlotModule.Task> implements MenuProvider {
    public static void getRecipe(DataGenContext<Item, AndesiteSwitchSlotModule> ctx, RegistrateRecipeProvider prov) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ctx.get())
                .pattern(" C ")
                .pattern("RBR")
                .pattern(" R ")
                .define('B', CNBItems.ANDESITE_MODULE_BASE)
                .define('C', AllBlocks.COGWHEEL)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_base", RegistrateRecipeProvider.has(CNBItems.ANDESITE_MODULE_BASE))
                .save(prov);
    }

    public AndesiteSwitchSlotModule(Properties props) {
        super("switch_slot", props, Task::new, Data::new);
    }

    @Override public ModuleTier getTier() { return ModuleTier.ANDESITE; }
    @Override public @NotNull Component getDisplayName() { return Component.translatable("item.create_neobots.andesite_switch_slot_module"); }
    @Override public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player player) {
        return SwitchSlotMenu.create(id, inv);
    }

    public static class Task extends ModuleTask<Data> {
        private boolean done = false;
        public Task(NeoBotEntity bot, Data data) { super(bot, data); }

        @Override public String getType() { return "switch_slot"; }
        @Override public void onStart() {
            if (data.getValue() >= bot.getInventoryCapacity()) throw NeoBotCrash.INVALID_SLOT;
            if (bot instanceof NeoIMainHanded handed) handed.setMainHand(data.getValue());
            done = true;
        }
        @Override public void onStop() {}
        @Override public void onFinish() {}
        @Override public boolean isDone() { return done; }
        @Override public void tick() {}
        @Override protected Object @NotNull [] getTranslateArgs() { return new Object[]{data.getValue() + 1}; }
    }

    public static class Data extends ModuleData {
        protected int value; // 0..8
        protected Data(Level level, ItemStack stack) {
            super(level, stack);
            this.value = Mth.clamp(tag.getInt("value"), 0, 8);
        }
        public int getValue() { return value; }
        public void setValue(int value) {
            this.value = Mth.clamp(value, 0, 8);
            tag.putInt("value", this.value);
        }
        @Override protected String getTranslateKey() { return "switch_slot"; }
        @Override public int getCooldown() { return 10; }
        @Override public void addTooltip(List<Component> tooltip, @NotNull TooltipContext ctx, @NotNull TooltipFlag flags) {
            tooltip.add(Component.translatable("module.create_neobots.switch_slot.tooltip.slot", value + 1)
                    .withStyle(ChatFormatting.AQUA));
        }
    }
}