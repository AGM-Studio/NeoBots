package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.AbstractScreen;
import xyz.agmstudio.neobots.menus.gui.Texture;
import xyz.agmstudio.neobots.modules.brass.BrassSwitchSlotModule;

import java.util.List;

public class SwitchSlotScreen extends AbstractScreen<SwitchSlotMenu> {
    private static final Texture BG = new Texture("textures/gui/charging_panel.png", 176, 203);

    private int value;
    private int mode;
    private boolean skipEmpty;
    private IconButton skipButton = null;

    public SwitchSlotScreen(SwitchSlotMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.value = menu.data.getValue();
        boolean isBrass = menu.data instanceof BrassSwitchSlotModule.Data;
        if (menu.data instanceof BrassSwitchSlotModule.Data brass) {
            this.mode = brass.getMode();
            this.skipEmpty = brass.getSkipEmpty();
        }

        addPlayerInventoryTitle(8, 110);
        addTitleCentered(4).withColor(0x582424);

        addScrollInput(27, 27, 52, 10).withRange(0, 9)
                .setState(value)
                .titled(Component.translatable("gui_term.create_neobots.value"))
                .calling(v -> {
                    this.value = v;
                    sendPacket(0, v);
                });

        addLabel(s -> Component.literal(mode == 0 ? "Slot " + (value + 1) : "+" + (value + 1)),
                30, 28).withColor(0xffffff).withShadow();

        if (isBrass) {
            addSelectionScrollInput(95, 27, 52, 10, List.of(
                    Component.translatable("gui_term.create_neobots.set_slot"),
                    Component.translatable("gui_term.create_neobots.next_n"),
                    Component.translatable("gui_term.create_neobots.prev_n")
            )).setState(mode).titled(Component.translatable("gui_term.create_neobots.mode")).calling(m -> {
                this.mode = m;
                sendPacket(1, m);
                updateIconButtons();
            });

            addLabel(s -> Component.translatable(switch (mode) {
                case 1 -> "gui_term.create_neobots.next_n";
                case 2 -> "gui_term.create_neobots.prev_n";
                default -> "gui_term.create_neobots.set_slot";
            }), 98, 28).withColor(0xffffff).withShadow();

            skipButton = addIconButton(25, 47, AllIcons.I_SKIP_MISSING).withCallback(() -> {
                skipEmpty = !skipEmpty;
                sendPacket(0, skipEmpty);
                updateIconButtons();
            });
            addLabel(s -> Component.translatable(skipEmpty ? "gui_term.create_neobots.skip_empty" : "gui_term.create_neobots.disabled"),
                    54, 52).withColor(() -> skipEmpty ? 0xffffff : 0x404040).withShadow();
        }

        addIconButton(148, 79, AllIcons.I_CONFIRM).withCallback(() -> {
            sendPacket(1, true);
            menu.getInventory().player.closeContainer();
        });
        updateIconButtons();
    }

    @Override protected void updateIconButtons() {
        if (skipButton != null) skipButton.active = mode != 0;
        super.updateIconButtons();
    }
    @Override protected boolean isIconButtonActive(IconButton button) { return button == skipButton && skipEmpty; }
    @Override protected Texture getBackground() { return BG; }
}