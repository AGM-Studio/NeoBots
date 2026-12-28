package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.ModuleScreen;
import xyz.agmstudio.neobots.modules.brass.BrassSwitchSlotModule;

import java.util.List;

public class SwitchSlotScreen extends ModuleScreen<SwitchSlotMenu> {
    private int value;
    private int mode;
    private ToggleButton skipToggle = null;

    public SwitchSlotScreen(SwitchSlotMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 55);
        this.value = menu.data.getValue();
        boolean isBrass = menu.data instanceof BrassSwitchSlotModule.Data;

        if (menu.data instanceof BrassSwitchSlotModule.Data brass) {
            this.mode = brass.getMode();
            skipToggle = addActionToggle(AllIcons.I_SKIP_MISSING, 0, brass.getSkipEmpty(),
                    Component.translatable("gui_term.create_neobots.skip_empty"));
        }

        int valueWidth = isBrass ? 68 : 140;
        addSlideBox(18, 25, valueWidth, s -> Component.literal(mode == 0 ? "Slot " + (value + 1) : "+" + (value + 1)))
                .withRange(0, 9)
                .setState(value)
                .titled(Component.translatable("gui_term.create_neobots.value"))
                .calling(v -> {
                    this.value = v;
                    sendPacket(0, v);
                });

        if (isBrass) {
            addSelectionSlideBox(90, 25, 68, List.of(
                    Component.translatable("gui_term.create_neobots.set_slot"),
                    Component.translatable("gui_term.create_neobots.next_n"),
                    Component.translatable("gui_term.create_neobots.prev_n")
            ), s -> Component.translatable(switch (mode) {
                case 1 -> "gui_term.create_neobots.next_n";
                case 2 -> "gui_term.create_neobots.prev_n";
                default -> "gui_term.create_neobots.set_slot";
            })).setState(mode).titled(Component.translatable("gui_term.create_neobots.mode")).calling(m -> {
                this.mode = m;
                sendPacket(1, m);
                updateIconButtons();
            });
        }
        updateIconButtons();
    }

    @Override protected void updateIconButtons() {
        if (skipToggle != null) skipToggle.button().active = mode != 0;
        super.updateIconButtons();
    }
}