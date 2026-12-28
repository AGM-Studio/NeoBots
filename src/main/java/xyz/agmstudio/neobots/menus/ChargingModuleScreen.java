package xyz.agmstudio.neobots.menus;

import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.ScrollInput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import xyz.agmstudio.neobots.menus.abstracts.ModuleScreen;
import xyz.agmstudio.neobots.utils.NeoBotsHelper;

import java.util.List;

public class ChargingModuleScreen extends ModuleScreen<ChargingModuleMenu> {
    private int mode;
    private int value;
    private int skipValue;
    private ScrollInput valueInput;
    private ScrollInput skipInput;

    public ChargingModuleScreen(ChargingModuleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 99);
        this.mode = menu.data.getMode();
        this.value = menu.data.getValue();
        this.skipValue = menu.data.getSkipValue();

        var skip = addActionToggle(AllIcons.I_SKIP_MISSING, menu.data.getSkip(), v -> {
            if (skipInput != null) skipInput.visible = v;
            sendPacket(0, v);
        }, Component.translatable("gui.create_neobots.tooltip.skip_charging"));

        var dynamic = addActionToggle(AllIcons.I_DICE, 1, menu.data.isDynamic(),
                Component.translatable("gui.create_neobots.tooltip.dynamic_target"));

        addTextBox(18, 25, 140, s -> {
            if (dynamic.get()) return Component.translatable("gui_term.create_neobots.use_memory");
            if (menu.data.getTarget() != null)
                return Component.translatable("gui_term.create_neobots.targeting", Component.literal(menu.data.getTarget().toShortString()));
            return Component.translatable("gui.create_neobots.not_target.block");
        }).withColor(() -> dynamic.get() || menu.data.getTarget() != null ? 0xffffff : 0xcc0000);

        valueInput = addSlideBox(18, 49, 66, s -> mode == 0 ? Component.literal(value + "%") : NeoBotsHelper.formatSeconds(value))
                .withRange(0, 3600)
                .setState(value)
                .titled(Component.translatable("gui_term.create_neobots.value"))
                .calling(v -> {
                    if (mode == 0 && v > 100) {
                        valueInput.setState(100);
                        this.value = 100;
                    } else this.value = v;
                    sendPacket(1, this.value);
                });

        addSelectionSlideBox(90, 49, 68, List.of(
                Component.translatable("gui_term.create_neobots.percent"),
                Component.translatable("gui_term.create_neobots.seconds")
        ), s -> Component.translatable(mode == 0 ? "gui_term.create_neobots.percent" : "gui_term.create_neobots.seconds"))
                .titled(Component.translatable("gui_term.create_neobots.mode"))
                .setState(mode)
                .calling(m -> {
                    this.mode = m;
                    if (this.mode == 0 && value > 100) {
                        valueInput.setState(100);
                        value = 100;
                        sendPacket(1, 100);
                    }
                    sendPacket(0, m);
                });

        skipInput = addSlideBox(18, 73, 140, s -> skip.get()
                ? Component.translatable("gui_term.create_neobots.skip_if_above", skipValue + "%")
                : Component.translatable("gui_term.create_neobots.disabled").withColor(0x999999))
                .withRange(0, 100)
                .setState(skipValue)
                .titled(Component.translatable("gui_term.create_neobots.value"))
                .calling(v -> {
                    this.skipValue = v;
                    sendPacket(2, v);
                });
        skipInput.visible = skip.get();
    }
}