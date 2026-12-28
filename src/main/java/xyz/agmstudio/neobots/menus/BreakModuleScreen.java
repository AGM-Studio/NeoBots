package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.ModuleScreen;

public class BreakModuleScreen extends ModuleScreen<BreakModuleMenu> {
    public BreakModuleScreen(BreakModuleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 75);

        var skip = addActionToggle(AllIcons.I_SKIP_MISSING, 0, menu.data.getSkip(),
                Component.translatable("gui.create_neobots.tooltip.skip_break"));
        var dynamic = addActionToggle(AllIcons.I_DICE, 1, menu.data.isDynamic(),
                Component.translatable("gui.create_neobots.tooltip.dynamic_target"));
        addActionToggle(AllIcons.I_TOOLBOX, 2, menu.data.getPickup(),
                Component.translatable("gui_term.create_neobots.pickup_drops"));

        addTextBox(18, 25, 140, s -> {
            if (dynamic.get()) return Component.translatable("gui_term.create_neobots.use_memory");
            if (menu.data.getTarget() != null)
                return menu.getInventory().player.level().getBlockState(menu.data.getTarget()).getBlock().getName()
                        .append(Component.literal(" (" + menu.data.getTarget().toShortString() + ")"));
            return Component.translatable("gui.create_neobots.not_target.block");
        }).withColor(() -> dynamic.get() || menu.data.getTarget() != null ? 0xffffff : 0xcc0000);

        addBrownSlotBox(19, 50);
        addTextBoxPointing(40, 49, 118, s -> Component.translatable(
                skip.get() ? "gui_term.create_neobots.skip_not_matched" : "gui_term.create_neobots.wait_match"));
    }
}