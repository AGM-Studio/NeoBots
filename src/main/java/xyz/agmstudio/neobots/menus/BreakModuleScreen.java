package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.AbstractScreen;
import xyz.agmstudio.neobots.menus.gui.Texture;

public class BreakModuleScreen extends AbstractScreen<BreakModuleMenu> {
    private static final Texture BG = new Texture("textures/gui/one_slot_panel.png", 176, 203);

    private boolean skip;
    private boolean pickup;
    private boolean dynamic;
    private final IconButton skipButton;
    private final IconButton pickupButton;
    private final IconButton dynamicButton;

    public BreakModuleScreen(BreakModuleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.skip = menu.data.getSkip();
        this.dynamic = menu.data.isDynamic();

        addPlayerInventoryTitle(8, 110);
        addTitleCentered(4).withColor(0x582424);

        skipButton = addIconButton(40, 79, AllIcons.I_SKIP_MISSING).withCallback(() -> {
            skip = !skip;
            sendPacket(0, skip);
            updateIconButtons();
        });
        skipButton.setToolTip(Component.translatable("gui.create_neobots.tooltip.skip_break"));
        dynamicButton = addIconButton(62, 79, AllIcons.I_DICE).withCallback(() -> {
            dynamic = !dynamic;
            sendPacket(2, dynamic);
            updateIconButtons();
        });
        dynamicButton.setToolTip(Component.translatable("gui_term.create_neobots.use_memory"));
        addIconButton(148, 79, AllIcons.I_CONFIRM).withCallback(() -> {
            sendPacket(1, true);
            menu.getInventory().player.closeContainer();
        });
        pickupButton = addIconButton(84, 79, AllIcons.I_TOOLBOX).withCallback(() -> {
            pickup = !pickup;
            sendPacket(3, pickup);
            updateIconButtons();
        });
        pickupButton.setToolTip(Component.translatable("gui_term.create_neobots.pickup_drops"));

        addLabel(s -> Component.translatable(skip ? "gui_term.create_neobots.skip_not_matched" : "gui_term.create_neobots.wait_match"),
                54, 52).withColor(0xffffff).withShadow();

        addLabel(s -> {
            if (dynamic) return Component.translatable("gui_term.create_neobots.use_memory");
            if (menu.data.getTarget() != null)
                return menu.getInventory().player.level().getBlockState(menu.data.getTarget()).getBlock().getName()
                        .append(Component.literal(" (" + menu.data.getTarget().toShortString() + ")"));
            return Component.translatable("gui.create_neobots.not_target.block");
        }, 30, 28).withColor(() -> dynamic || menu.data.getTarget() != null ? 0xffffff : 0xcc0000).withShadow();
        updateIconButtons();
    }

    @Override protected boolean isIconButtonActive(IconButton button) {
        if (button == skipButton) return skip;
        if (button == pickupButton) return pickup;
        if (button == dynamicButton) return dynamic;
        return false;
    }
    @Override protected Texture getBackground() { return BG; }
}