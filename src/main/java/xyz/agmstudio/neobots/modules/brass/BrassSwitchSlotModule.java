package xyz.agmstudio.neobots.modules.brass;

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
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleItem;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleTier;
import xyz.agmstudio.neobots.modules.abstracts.task.ModuleTask;
import xyz.agmstudio.neobots.modules.andesite.AndesiteSwitchSlotModule;
import xyz.agmstudio.neobots.robos.NeoBotCrash;
import xyz.agmstudio.neobots.robos.NeoBotEntity;
import xyz.agmstudio.neobots.robos.NeoIMainHanded;

import java.util.List;

public class BrassSwitchSlotModule extends ModuleItem<BrassSwitchSlotModule.Data, BrassSwitchSlotModule.Task> implements MenuProvider {
    public static void getRecipe(DataGenContext<Item, BrassSwitchSlotModule> ctx, RegistrateRecipeProvider prov) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ctx.get())
                .pattern(" C ")
                .pattern("RBR")
                .pattern(" S ")
                .define('B', CNBItems.BRASS_MODULE_BASE)
                .define('S', CNBItems.ANDESITE_SWITCH_SLOT_MODULE)
                .define('C', AllBlocks.COGWHEEL)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_base", RegistrateRecipeProvider.has(CNBItems.BRASS_MODULE_BASE))
                .save(prov);
    }

    public BrassSwitchSlotModule(Properties props) {
        super("brass_switch_slot", props, Task::new, Data::new);
    }

    @Override public ModuleTier getTier() { return ModuleTier.BRASS; }
    @Override public @NotNull Component getDisplayName() { return Component.translatable("item.create_neobots.brass_switch_slot_module"); }
    @Override public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player player) {
        return SwitchSlotMenu.create(id, inv);
    }

    public static class Task extends ModuleTask<Data> {
        private boolean done = false;
        private int chosenSlot = 0;

        public Task(NeoBotEntity bot, Data data) { super(bot, data); }

        @Override public String getType() { return "brass_switch_slot"; }
        @Override public void onStart() {
            if (!(bot instanceof NeoIMainHanded handed)) {
                done = true;
                return;
            }
            int cap = bot.getInventoryCapacity();
            if (data.getMode() == 0) { // Direct slot (0..8)
                if (data.getValue() >= cap) throw NeoBotCrash.INVALID_SLOT;
                chosenSlot = data.getValue();
            } else { // 1 = Next N, 2 = Prev N
                int dir = data.getMode() == 1 ? 1 : -1;
                int step = data.getValue() + 1; // stored 0..8 -> step 1..9
                int next = Math.floorMod(handed.getMainHand() + dir * step, cap);

                if (data.getSkipEmpty()) {
                    for (int i = 0; i < cap; i++) {
                        int candidate = Math.floorMod(next + dir * i, cap);
                        if (!bot.getInventory().getItem(candidate).isEmpty()) {
                            next = candidate;
                            break;
                        }
                    }
                }
                chosenSlot = next;
            }
            handed.setMainHand(chosenSlot);
            done = true;
        }
        @Override public void onStop() {}
        @Override public void onFinish() {}
        @Override public boolean isDone() { return done; }
        @Override public void tick() {}
        @Override protected Object @NotNull [] getTranslateArgs() { return new Object[]{chosenSlot + 1}; }
    }

    public static class Data extends AndesiteSwitchSlotModule.Data {
        private int mode; // 0 = Set, 1 = Next N, 2 = Prev N
        private boolean skipEmpty;

        protected Data(Level level, ItemStack stack) {
            super(level, stack);
            this.mode = Mth.clamp(tag.getInt("mode"), 0, 2);
            this.skipEmpty = tag.getBoolean("skip_empty");
        }

        public int getMode() { return mode; }
        public void setMode(int mode) {
            this.mode = Mth.clamp(mode, 0, 2);
            tag.putInt("mode", this.mode);
        }

        public boolean getSkipEmpty() { return skipEmpty; }
        public void setSkipEmpty(boolean skipEmpty) {
            this.skipEmpty = skipEmpty;
            tag.putBoolean("skip_empty", skipEmpty);
        }

        @Override protected String getTranslateKey() { return "brass_switch_slot"; }
        @Override public int getCooldown() { return 2; }
        @Override public void addTooltip(List<Component> tooltip, @NotNull TooltipContext ctx, @NotNull TooltipFlag flags) {
            String trans = "module.create_neobots.brass_switch_slot.tooltip.";
            tooltip.add(Component.translatable(trans + "mode." + mode, value + 1).withStyle(ChatFormatting.AQUA));
            if (mode != 0 && skipEmpty)
                tooltip.add(Component.translatable(trans + "skip_empty").withStyle(ChatFormatting.GRAY));
        }
    }
}