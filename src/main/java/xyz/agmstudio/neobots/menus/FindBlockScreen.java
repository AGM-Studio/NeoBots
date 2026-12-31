package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.ModuleScreen;

import java.util.List;

public class FindBlockScreen extends ModuleScreen<FindBlockMenu> {
    private int order;

    public FindBlockScreen(FindBlockMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 75);
        this.order = menu.data.getOrder();

        var skip = addActionToggle(AllIcons.I_SKIP_MISSING, 0, menu.data.getSkip(),
                Component.translatable("gui.create_neobots.tooltip.skip_find"));

        addSelectionSlideBox(18, 25, 140, List.of(
                Component.translatable("gui_term.create_neobots.order_closest"),
                Component.translatable("gui_term.create_neobots.order_highest"),
                Component.translatable("gui_term.create_neobots.order_lowest")
        ), s -> Component.translatable(switch (order) {
            case 1 -> "gui_term.create_neobots.order_highest";
            case 2 -> "gui_term.create_neobots.order_lowest";
            default -> "gui_term.create_neobots.order_closest";
        })).setState(order)
                .titled(Component.translatable("gui_term.create_neobots.search_order"))
                .calling(v -> {
                    order = v;
                    sendPacket(0, v);
                });

        addBrownSlotBox(20, 51);
        addTextBoxPointing(40, 49, 118, s -> Component.translatable(
                skip.get() ? "gui_term.create_neobots.skip_not_found" : "gui_term.create_neobots.wait_found"));
    }
}