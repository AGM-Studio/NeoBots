package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.AbstractScreen;
import xyz.agmstudio.neobots.menus.gui.Texture;
import xyz.agmstudio.neobots.modules.abstracts.item.TargetedModuleItem;
import xyz.agmstudio.neobots.utils.NeoBotsHelper;

public class TransferModuleScreen extends AbstractScreen<TransferModuleMenu> {
    private static final Texture BG = new Texture("textures/gui/one_slot_panel.png", 176, 203);

    private int count;
    private boolean skip;
    private boolean dynamic;
    private final IconButton skipButton;
    private IconButton dynamicButton = null;

    public TransferModuleScreen(TransferModuleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);

        this.count = menu.data.getCount();
        this.skip = menu.data.getSkip();
        this.dynamic = menu.data.isDynamic();

        addPlayerInventoryTitle(8, 110);

        addScrollInput(51, 51, 96, 10).withRange(1, 577)
                .setState(menu.data.getCount())
                .titled(Component.translatable("gui_term.create_neobots.count"))
                .calling(value -> {
                    count = value;
                    sendPacket(0, count);
                });

        skipButton = addIconButton(40, 79, AllIcons.I_SKIP_MISSING).withCallback(() -> {
            skip = !skip;
            sendPacket(0, skip);
            updateIconButtons();
        });
        skipButton.setToolTip(Component.translatable("gui.create_neobots.tooltip.skip_transfer"));

        if (menu.module.getItem() instanceof TargetedModuleItem<?, ?> tm && tm.supportsDynamicTarget()) {
            dynamicButton = addIconButton(62, 79, AllIcons.I_DICE).withCallback(() -> {
                dynamic = !dynamic;
                sendPacket(2, dynamic);
                updateIconButtons();
            });
            dynamicButton.setToolTip(Component.translatable("gui.create_neobots.tooltip.dynamic_target"));
        }

        addIconButton(148, 79, AllIcons.I_CONFIRM).withCallback(() -> {
            sendPacket(1, true);
            menu.getInventory().player.closeContainer();
        });


        addTitleCentered(4).withColor(0x582424);
        addLabel(s -> NeoBotsHelper.countAsStacks(count), 54, 52).withColor(0xffffff).withShadow();

        addLabel(s -> {
            if (dynamic) return Component.translatable("gui_term.create_neobots.use_memory");
            if (menu.data.getTarget() != null) {
                return menu.getInventory().player.level().getBlockState(menu.data.getTarget()).getBlock().getName()
                        .append(Component.literal(" (" + menu.data.getTarget().toShortString() + ")"));
            }
            return Component.translatable("gui.create_neobots.not_target.container");
        }, 30, 28).withColor(() -> dynamic || menu.data.getTarget() != null ? 0xffffff : 0xcc0000).withShadow();

        updateIconButtons();
    }

    @Override protected boolean isIconButtonActive(IconButton button) {
        if (button == skipButton) return skip;
        if (button == dynamicButton) return dynamic;
        return false;
    }

    @Override protected Texture getBackground() {
        return BG;
    }
}