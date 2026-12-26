package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.AbstractScreen;
import xyz.agmstudio.neobots.menus.gui.Texture;

public class PlaceModuleScreen extends AbstractScreen<PlaceModuleMenu> {
    private static final Texture BG = new Texture("textures/gui/one_slot_panel.png", 176, 203);

    private boolean skip;
    private boolean sneak;
    private final IconButton skipButton;
    private final IconButton sneakButton;

    public PlaceModuleScreen(PlaceModuleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.skip = menu.data.getSkip();
        this.sneak = menu.data.getSneak();

        addPlayerInventoryTitle(8, 110);
        addTitleCentered(4).withColor(0x582424);

        skipButton = addIconButton(40, 79, AllIcons.I_SKIP_MISSING).withCallback(() -> {
            skip = !skip;
            sendPacket(0, skip);
            updateIconButtons();
        });
        sneakButton = addIconButton(62, 79, AllIcons.I_PRIORITY_LOW).withCallback(() -> {
            sneak = !sneak;
            sendPacket(2, sneak);
            updateIconButtons();
        });
        sneakButton.setToolTip(Component.translatable("gui_term.create_neobots.sneak_place"));

        addIconButton(148, 79, AllIcons.I_CONFIRM).withCallback(() -> {
            sendPacket(1, true);
            menu.getInventory().player.closeContainer();
        });

        addLabel(s -> Component.translatable(skip ? "gui_term.create_neobots.skip_occupied" : "gui_term.create_neobots.wait_space"),
                54, 52).withColor(0xffffff).withShadow();

        int targetColor = 0xcc0000;
        Component target = Component.translatable("gui.create_neobots.not_target.block");
        if (menu.data.isDynamic()) {
            targetColor = 0xd46bff;
            target = Component.translatable("module.create_neobots.abstract.dynamic_target");
        } else if (menu.data.getTarget() != null) {
            targetColor = 0xffffff;
            target = Component.literal(menu.data.getTarget().toShortString());
        }
        addLabel(target, 30, 28).withColor(targetColor).withShadow();
        updateIconButtons();
    }

    @Override protected boolean isIconButtonActive(IconButton button) {
        if (button == skipButton) return skip;
        if (button == sneakButton) return sneak;
        return false;
    }
    @Override protected Texture getBackground() { return BG; }
}