package xyz.agmstudio.neobots.menus.abstracts;

import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;
import net.createmod.catnip.gui.element.ScreenElement;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import xyz.agmstudio.neobots.menus.gui.FrameTexture;
import xyz.agmstudio.neobots.menus.gui.HFrameTexture;
import xyz.agmstudio.neobots.menus.gui.Texture;

import java.util.function.Consumer;

public abstract class ModuleScreen<T extends AbstractMenu> extends AbstractScreen<T> {
    public static final int PANEL_WIDTH = 176;
    public static final int ACTION_BAR_HEIGHT = 30;
    public static final int X_OFFSET = 2;
    public static final int INV_GAP = -1;

    protected final int panelHeight;
    protected final int actionBarY;
    protected final int inventoryY;
    private int nextActionX = 40;

    protected IconButton confirmButton;

    public ModuleScreen(T menu, Inventory inv, Component title, int panelHeight) {
        super(menu, inv, title, PANEL_WIDTH, panelHeight + ACTION_BAR_HEIGHT + INV_GAP + Texture.PLAYER_INVENTORY.sizeY);
        this.panelHeight = panelHeight;
        this.actionBarY = panelHeight;
        this.inventoryY = panelHeight + ACTION_BAR_HEIGHT + INV_GAP;

        addTextureDrawer(Texture.PLAYER_INVENTORY.at(0, inventoryY, true));
        addPlayerInventoryTitle(8, inventoryY + 8);

        int width = PANEL_WIDTH - 2 * X_OFFSET;
        addTextureDrawer(FrameTexture.BRASS_BOTTOMLESS_FRAME.resize(width, panelHeight).at(X_OFFSET, 0, true));
        addTitleCentered(4).withColor(0x582424);

        addTextureDrawer(HFrameTexture.ACTION_BAR.at(X_OFFSET, actionBarY, width, true));
        addSlotBox(18, actionBarY + 7);

        confirmButton = addIconButton(PANEL_WIDTH - 27, actionBarY + 6, AllIcons.I_CONFIRM).withCallback(() -> {
            sendPacket(-1, true);
            menu.getInventory().player.closeContainer();
        });
    }

    protected IconButton addActionButton(AllIcons icon, Runnable onPress) {
        IconButton btn = addIconButton(nextActionX, actionBarY + 6, icon).withCallback(onPress);
        nextActionX += 22;
        return btn;
    }
    protected ToggleButton addActionToggle(ScreenElement icon, int packetId, boolean initial, @Nullable Component tooltip) {
        return addActionToggle(icon, initial, v -> sendPacket(packetId, v), tooltip);
    }
    protected ToggleButton addActionToggle(ScreenElement icon, boolean initial, Consumer<Boolean> onToggle, @Nullable Component tooltip) {
        ToggleButton toggle = addToggleButton(nextActionX, actionBarY + 6, icon, initial, onToggle, tooltip);
        nextActionX += 22;
        return toggle;
    }
}