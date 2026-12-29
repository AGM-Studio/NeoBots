package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.ModuleScreen;
import xyz.agmstudio.neobots.utils.NeoBotsHelper;

public class DropModuleScreen extends ModuleScreen<DropModuleMenu> {
    private int count;

    public DropModuleScreen(DropModuleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 75);
        this.count = menu.data.getCount();

        addActionToggle(AllIcons.I_SKIP_MISSING, 0, menu.data.getSkip(),
                Component.translatable("gui.create_neobots.tooltip.skip_drop"));
        var dynamic = addActionToggle(AllIcons.I_DICE, 1, menu.data.isDynamic(),
                Component.translatable("gui.create_neobots.tooltip.dynamic_target"));
        addActionToggle(AllIcons.I_TOOLBOX, 2, menu.data.isHandOnly(),
                Component.translatable("gui_term.create_neobots.hand_only"));

        addTextBox(18, 25, 140, s -> {
            if (dynamic.get()) return Component.translatable("gui_term.create_neobots.use_memory");
            if (menu.data.getTarget() != null)
                return menu.getInventory().player.level().getBlockState(menu.data.getTarget()).getBlock().getName()
                        .append(Component.literal(" (" + menu.data.getTarget().toShortString() + ")"));
            return Component.translatable("module.create_neobots.brass_drop.tooltip.no_target");
        }).withColor(() -> dynamic.get() ? 0xd46bff : 0xffffff);

        addBrownSlotBox(20, 51);
        addSlideBoxPointing(40, 49, 118, s -> NeoBotsHelper.countAsStacks(count))
                .withRange(1, 577)
                .setState(count)
                .titled(Component.translatable("gui_term.create_neobots.count"))
                .calling(v -> {
                    count = v;
                    sendPacket(0, v);
                });
    }
}