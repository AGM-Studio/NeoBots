package xyz.agmstudio.neobots.menus.abstracts;

import com.simibubi.create.foundation.gui.widget.IconButton;
import com.simibubi.create.foundation.gui.widget.ScrollInput;
import com.simibubi.create.foundation.gui.widget.SelectionScrollInput;
import net.createmod.catnip.gui.element.ScreenElement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.agmstudio.neobots.containers.slotgroups.ClientSlotGroup;
import xyz.agmstudio.neobots.menus.gui.Drawable;
import xyz.agmstudio.neobots.menus.gui.HFrameTexture;
import xyz.agmstudio.neobots.menus.gui.Label;
import xyz.agmstudio.neobots.menus.gui.Texture;
import xyz.agmstudio.neobots.network.MenuPacket;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public abstract class AbstractScreen<T extends AbstractMenu> extends AbstractContainerScreen<T> {
    protected final List<Consumer<AbstractScreen<?>>> onInitActions = new ArrayList<>();
    protected final Map<IconButton, BooleanSupplier> iconButtonStates = new HashMap<>();
    protected final List<Supplier<Drawable.Drawer>> drawers = new ArrayList<>();
    protected final List<WidgetHolder<?>> widgets = new ArrayList<>();
    protected final List<Supplier<Label>> labels = new ArrayList<>();
    protected final List<ClientSlotGroup> groups = new ArrayList<>();

    protected int screenWidth;
    protected int screenHeight;

    public AbstractScreen(T menu, Inventory inv, Component title) {
        super(menu, inv, title);
        Texture bg = getBackground();
        this.screenWidth = bg != null ? bg.sizeX : 176;
        this.screenHeight = bg != null ? bg.sizeY : 166;
        this.imageWidth = this.screenWidth;
        this.imageHeight = this.screenHeight;
    }

    public AbstractScreen(T menu, Inventory inv, Component title, int width, int height) {
        super(menu, inv, title);
        this.screenWidth = width;
        this.screenHeight = height;
        this.imageWidth = width;
        this.imageHeight = height;
    }

    public Component getPlayerInventoryTitle() {
        return playerInventoryTitle;
    }

    @Override
    protected void init() {
        super.init();

        onInitActions.forEach(c -> c.accept(this));
        for (WidgetHolder<?> widget : widgets) addRenderableWidget(widget.init(this));
    }

    @Override public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override protected void renderBg(@NotNull GuiGraphics g, float partialTick, int x, int y) {
        drawers.stream().map(Supplier::get).filter(Objects::nonNull).forEach(d -> d.draw(this, g, true));
        groups.forEach(group -> group.renderBg(this, g, true));

        Texture bg = getBackground();
        if (bg != null) bg.draw(g, leftPos, topPos);

        drawers.stream().map(Supplier::get).filter(Objects::nonNull).forEach(d -> d.draw(this, g, false));
        groups.forEach(group -> group.renderBg(this, g, false));

        groups.forEach(group -> group.render(this, g));
    }

    protected @Nullable Texture getBackground() {
        return null;
    }
    public int getWidth() {
        return screenWidth;
    }
    public int getHeight() {
        return screenHeight;
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        labels.stream().map(Supplier::get).filter(Objects::nonNull).forEach(l -> l.render(this, g));
        groups.forEach(group -> group.renderLabels(this, g));
    }

    public void offsetTop(int i) {
        this.topPos += i;
    }
    public void offsetLeft(int i) {
        this.leftPos += i;
    }
    public void offset(int t, int l) {
        this.topPos += t;
        this.leftPos += l;
    }

    // ---- Element Generators
    protected Label addLabel(Function<AbstractScreen<?>, Component> text, int x, int y) {
        Label label = new Label(text, x, y);
        this.labels.add(() -> label);
        return label;
    }
    protected Label addLabel(Component text, int x, int y) {
        return addLabel(s -> text, x, y);
    }
    public void addLabel(Supplier<Label> label) {
        this.labels.add(label);
    }
    protected Label addTitle(int x, int y) {
        return addLabel(AbstractScreen::getTitle, x, y);
    }
    protected Label addTitleCentered(int y) {
        return addLabel(AbstractScreen::getTitle, getWidth() / 2, y).centered();
    }
    protected Label addPlayerInventoryTitle(int x, int y) {
        return addLabel(AbstractScreen::getPlayerInventoryTitle, x, y);
    }

    protected ScrollInput addScrollInput(int x, int y, int w, int h) {
        ScrollInput input = new ScrollInput(x, y, w, h);
        this.widgets.add(new WidgetHolder<>(input, x, y));
        return input;
    }
    protected SelectionScrollInput addSelectionScrollInput(int x, int y, int w, int h, List<? extends Component> options) {
        SelectionScrollInput input = new SelectionScrollInput(x, y, w, h);
        this.widgets.add(new WidgetHolder<>(input, x, y));
        input.forOptions(options);
        return input;
    }
    protected Button addButton(String text, Button.OnPress onPress, int x, int y, int w, int h) {
        return addButton(Component.translatable(text), onPress, x, y, w, h);
    }
    protected Button addButton(Component text, Button.OnPress onPress, int x, int y, int w, int h) {
        Button button = Button.builder(text, onPress).pos(x, y).size(w, h).build();
        this.widgets.add(new  WidgetHolder<>(button, x, y));
        return button;
    }

    protected IconButton addIconButton(int x, int y, ScreenElement element) {
        IconButton button = new IconButton(x, y, element);
        this.widgets.add(new WidgetHolder<>(button, x, y));
        return button;
    }

    protected ToggleButton addToggleButton(int x, int y, ScreenElement icon, int packetId, boolean initial, @Nullable Component tooltip) {
        return addToggleButton(x, y, icon, initial, v -> sendPacket(packetId, v), tooltip);
    }
    protected ToggleButton addToggleButton(int x, int y, ScreenElement icon, boolean initial, Consumer<Boolean> onToggle, @Nullable Component tooltip) {
        ToggleButton[] holder = new ToggleButton[1];
        IconButton btn = addIconButton(x, y, icon).withCallback(() -> {
            boolean next = !holder[0].get();
            holder[0].set(next);
            onToggle.accept(next);
            updateIconButtons();
        });
        if (tooltip != null) btn.setToolTip(tooltip);
        holder[0] = new ToggleButton(btn, initial);
        iconButtonStates.put(btn, holder[0]::get);
        return holder[0];
    }

    protected void updateIconButtons() {
        for (WidgetHolder<?> widget : widgets) {
            if (widget.get() instanceof IconButton button) {
                BooleanSupplier state = iconButtonStates.get(button);
                button.green = state != null ? state.getAsBoolean() : isIconButtonActive(button);
            }
        }
    }
    protected boolean isIconButtonActive(IconButton button) {
        return false;
    }

    public void addTextureDrawer(Supplier<Drawable.Drawer> drawer) {
        this.drawers.add(drawer);
    }
    public void addTextureDrawer(Drawable.Drawer drawer) {
        this.drawers.add(() -> drawer);
    }
    public void addInitListener(Consumer<AbstractScreen<?>> consumer) {
        this.onInitActions.add(consumer);
    }

    public void registerSlotGroup(ClientSlotGroup holder) {
        groups.add(holder);
    }

    protected Label addTextBox(int x, int y, int width, Function<AbstractScreen<?>, Component> text) {
        return addTextBox(HFrameTexture.TEXT_BOX, x, y, width, text);
    }
    protected Label addTextBoxPointing(int x, int y, int width, Function<AbstractScreen<?>, Component> text) {
        return addTextBox(HFrameTexture.TEXT_BOX_POINTING, x, y, width, text);
    }
    protected Label addTextBox(@NotNull HFrameTexture frame, int x, int y, int width, Function<AbstractScreen<?>, Component> text) {
        addTextureDrawer(frame.at(x, y, width, false));
        return addLabel(text, x + frame.left + 2, y + 6).withColor(0xffffff).withShadow();
    }

    protected ScrollInput addSlideBox(int x, int y, int width, Function<AbstractScreen<?>, Component> text) {
        return addSlideBox(HFrameTexture.SLIDE_BOX, x, y, width, text);
    }
    protected ScrollInput addSlideBoxPointing(int x, int y, int width, Function<AbstractScreen<?>, Component> text) {
        return addSlideBox(HFrameTexture.SLIDE_BOX_POINTING, x, y, width, text);
    }
    protected ScrollInput addSlideBox(@NotNull HFrameTexture frame, int x, int y, int width, Function<AbstractScreen<?>, Component> text) {
        addTextureDrawer(frame.at(x, y, width + 3, false));
        int innerX = x + frame.left;
        int innerW = width - frame.left - frame.right + 3;
        ScrollInput input = addScrollInput(innerX, y + 3, innerW, 14);
        addLabel(text, innerX + 2, y + 6).withColor(0xffffff).withShadow();
        return input;
    }
    protected SelectionScrollInput addSelectionSlideBox(int x, int y, int width, List<? extends Component> options, Function<AbstractScreen<?>, Component> text) {
        return addSelectionSlideBox(HFrameTexture.SLIDE_BOX_POINTING, x, y, width, options, text);
    }
    protected SelectionScrollInput addSelectionSlideBox(@NotNull HFrameTexture frame, int x, int y, int width, List<? extends Component> options, Function<AbstractScreen<?>, Component> text) {
        addTextureDrawer(frame.at(x, y, width + 3, false));
        int innerX = x + frame.left;
        int innerW = width - frame.left - frame.right + 3;
        SelectionScrollInput input = addSelectionScrollInput(innerX, y + 3, innerW, 14, options);
        addLabel(text, innerX + 2, y + 6).withColor(0xffffff).withShadow();
        return input;
    }

    protected void addSlotBox(int slotX, int slotY) {
        addTextureDrawer(Texture.SIMPLE_SLOT.at(slotX - 1, slotY - 1, false));
    }
    protected void addBrownSlotBox(int slotX, int slotY) {
        addTextureDrawer(Texture.SLOT_TEXTURE.at(slotX - 1, slotY - 1, false));
    }

    // ---- Packets
    protected void sendPacket(int id, int value) {
        PacketDistributor.sendToServer(new MenuPacket.IntegerPayload(id, value));
    }
    protected void sendPacket(int id, double value) {
        PacketDistributor.sendToServer(new MenuPacket.DoublePayload(id, value));
    }
    protected void sendPacket(int id, boolean value) {
        PacketDistributor.sendToServer(new MenuPacket.BooleanPayload(id, value));
    }
    protected void sendPacket(int id, String value) {
        PacketDistributor.sendToServer(new MenuPacket.StringPayload(id, value));
    }

    // ---- Classes
    public static final class ToggleButton {
        private final IconButton button;
        private boolean value;

        private ToggleButton(IconButton button, boolean initial) {
            this.button = button;
            this.value = initial;
            this.button.green = initial;
        }

        public boolean get() { return value; }
        public void set(boolean value) {
            this.value = value;
            this.button.green = value;
        }
        public IconButton button() { return button; }
    }
}