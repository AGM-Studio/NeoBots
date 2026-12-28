package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.ModuleScreen;

public class PlaceModuleScreen extends ModuleScreen<PlaceModuleMenu> {
    private boolean skip;
    private boolean dynamic;
    private final IconButton skipButton;
    private final IconButton dynamicButton;

    public PlaceModuleScreen(PlaceModuleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 55);
        this.skip = menu.data.getSkip();
        this.dynamic = menu.data.isDynamic();

        addTextBox(18, 25, 140, s -> {
            if (dynamic) return Component.translatable("module.create_neobots.abstract.dynamic_target");
            if (menu.data.getTarget() != null) return Component.translatable("gui_term.create_neobots.targeting", Component.literal(menu.data.getTarget().toShortString()));
            return Component.translatable("gui.create_neobots.not_target.block");
        }).withColor(() -> dynamic || menu.data.getTarget() != null ? 0xffffff : 0xcc0000);

        skipButton = addActionButton(AllIcons.I_SKIP_MISSING, () -> {
            skip = !skip;
            sendPacket(0, skip);
            updateIconButtons();
        });
        skipButton.setToolTip(Component.translatable("gui.create_neobots.tooltip.skip_place"));

        dynamicButton = addActionButton(AllIcons.I_DICE, () -> {
            dynamic = !dynamic;
            sendPacket(1, dynamic);
            updateIconButtons();
        });
        dynamicButton.setToolTip(Component.translatable("gui_term.create_neobots.dynamic_target"));

        updateIconButtons();
    }

    @Override protected boolean isIconButtonActive(IconButton button) {
        if (button == skipButton) return skip;
        if (button == dynamicButton) return dynamic;
        return false;
    }
}