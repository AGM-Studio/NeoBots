package xyz.agmstudio.neobots.modules.andesite;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.index.CNBItems;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleData;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleItem;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleTier;
import xyz.agmstudio.neobots.modules.abstracts.task.ModuleTask;
import xyz.agmstudio.neobots.robos.NeoBotEntity;
import xyz.agmstudio.neobots.robos.NeoIMainHanded;
import xyz.agmstudio.neobots.robos.roller.NeoBotRollerEntity;

import java.util.List;

public class AndesiteDropModule extends ModuleItem<AndesiteDropModule.Data, AndesiteDropModule.Task> {
    public static void getRecipe(DataGenContext<Item, AndesiteDropModule> ctx, RegistrateRecipeProvider prov) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ctx.get())
                .pattern(" R ")
                .pattern("IBI")
                .pattern(" D ")
                .define('B', CNBItems.ANDESITE_MODULE_BASE)
                .define('D', Items.DROPPER)
                .define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_base", RegistrateRecipeProvider.has(CNBItems.ANDESITE_MODULE_BASE))
                .save(prov);
    }

    public AndesiteDropModule(Properties props) {
        super("drop", props, Task::new, Data::new);
    }

    @Override public ModuleTier getTier() { return ModuleTier.ANDESITE; }

    public static class Task extends ModuleTask<Data> {
        private boolean done = false;
        private int dropped = 0;

        public Task(NeoBotEntity bot, Data data) { super(bot, data); }

        @Override public String getType() { return "drop"; }
        @Override public void onStart() {
            if (bot.level().isClientSide || !(bot instanceof NeoIMainHanded handed)) {
                done = true;
                return;
            }
            int slot = handed.getMainHand();
            ItemStack extracted = new InvWrapper(bot.getInventory()).extractItem(slot, 64, false);
            if (!extracted.isEmpty()) {
                dropped = extracted.getCount();
                Vec3 pos = bot.position().add(0, 0.4, 0);
                Vec3 vel = bot.getLookAngle().scale(0.15);
                ItemEntity entity = new ItemEntity(bot.level(), pos.x, pos.y, pos.z, extracted);
                entity.setDeltaMovement(vel.x, 0.1, vel.z);
                bot.level().addFreshEntity(entity);
                if (bot instanceof NeoBotRollerEntity roller) roller.triggerInteractAnimation();
            }
            done = true;
        }
        @Override public void onStop() {}
        @Override public void onFinish() {}
        @Override public boolean isDone() { return done; }
        @Override public void tick() {}
        @Override protected Object @NotNull [] getTranslateArgs() { return new Object[]{dropped}; }
    }

    public static class Data extends ModuleData {
        protected Data(Level level, ItemStack stack) { super(level, stack); }
        @Override protected String getTranslateKey() { return "drop"; }
        @Override public int getCooldown() { return 10; }
        @Override public void addTooltip(@NotNull List<Component> tooltip, @NotNull TooltipContext ctx, @NotNull TooltipFlag flags) {}
    }
}