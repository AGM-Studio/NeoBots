package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.ModuleScreen;

public class PlaceModuleScreen extends ModuleScreen<PlaceModuleMenu> {
    private boolean skip;
    private boolean dynamic;

    public PlaceModuleScreen(PlaceModuleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 55);

        addActionToggle(AllIcons.I_SKIP_MISSING, 0, menu.data.getSkip(),
                Component.translatable("gui.create_neobots.tooltip.skip_place"));
        var dynamic = addActionToggle(AllIcons.I_DICE, 1, menu.data.isDynamic(),
                Component.translatable("gui.create_neobots.tooltip.dynamic_target"));

        addTextBox(18, 25, 140, s -> {
            if (dynamic.get()) return Component.translatable("gui_term.create_neobots.use_memory");
            if (menu.data.getTarget() != null)
                return Component.translatable("gui_term.create_neobots.targeting", Component.literal(menu.data.getTarget().toShortString()));
            return Component.translatable("gui.create_neobots.not_target.block");
        }).withColor(() -> dynamic.get() || menu.data.getTarget() != null ? 0xffffff : 0xcc0000);
    }
}