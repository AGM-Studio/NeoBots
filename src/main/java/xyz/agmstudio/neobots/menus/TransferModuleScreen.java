package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.ModuleScreen;
import xyz.agmstudio.neobots.modules.abstracts.item.TargetedModuleItem;
import xyz.agmstudio.neobots.utils.NeoBotsHelper;

public class TransferModuleScreen extends ModuleScreen<TransferModuleMenu> {
    private int count;

    public TransferModuleScreen(TransferModuleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 75);
        this.count = menu.data.getCount();

        addActionToggle(AllIcons.I_SKIP_MISSING, 0, menu.data.getSkip(),
                Component.translatable("gui.create_neobots.tooltip.skip_transfer"));

        final ToggleButton dynamic = (menu.module.getItem() instanceof TargetedModuleItem<?, ?> tm && tm.supportsDynamicTarget())
                ? addActionToggle(AllIcons.I_DICE, 1, menu.data.isDynamic(),
                Component.translatable("gui.create_neobots.tooltip.dynamic_target"))
                : null;

        addTextBox(18, 25, 140, s -> {
            if (dynamic != null && dynamic.get()) return Component.translatable("gui_term.create_neobots.use_memory");
            if (menu.data.getTarget() != null)
                return menu.getInventory().player.level().getBlockState(menu.data.getTarget()).getBlock().getName()
                        .append(Component.literal(" (" + menu.data.getTarget().toShortString() + ")"));
            return Component.translatable("gui.create_neobots.not_target.container");
        }).withColor(() -> (dynamic != null && dynamic.get()) || menu.data.getTarget() != null ? 0xffffff : 0xcc0000);

        addBrownSlotBox(19, 50);
        addSlideBoxPointing(40, 49, 118, s -> NeoBotsHelper.countAsStacks(count))
                .withRange(1, 577)
                .setState(count)
                .titled(Component.translatable("gui_term.create_neobots.count"))
                .calling(value -> {
                    count = value;
                    sendPacket(0, count);
                });
    }
}