package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.ModuleScreen;

public class MoveToScreen extends ModuleScreen<MoveToMenu> {
    private int distance;

    public MoveToScreen(MoveToMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 55);
        this.distance = menu.data.getDistance();

        var dynamic = addActionToggle(AllIcons.I_DICE, 0, menu.data.isDynamic(),
                Component.translatable("gui.create_neobots.tooltip.dynamic_target"));

        addTextBox(18, 25, 96, s -> {
            if (dynamic.get()) return Component.translatable("gui_term.create_neobots.use_memory");
            if (menu.data.getTarget() != null)
                return Component.literal(menu.data.getTarget().toShortString());
            return Component.translatable("gui.create_neobots.not_target.block");
        }).withColor(() -> dynamic.get() || menu.data.getTarget() != null ? 0xffffff : 0xcc0000);

        addSlideBox(118, 25, 40, s -> Component.literal(distance + "m"))
                .withRange(0, 4)
                .setState(distance)
                .titled(Component.translatable("gui_term.create_neobots.distance"))
                .calling(v -> {
                    distance = v;
                    sendPacket(0, v);
                });
    }
}