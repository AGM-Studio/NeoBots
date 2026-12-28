package xyz.agmstudio.neobots.menus.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import xyz.agmstudio.neobots.NeoBots;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class HFrameTexture implements Drawable {
    // Adjust paths/sizes/margins to match your exported slices (see texture guide below)
    public static final HFrameTexture TEXT_BOX            = new HFrameTexture("textures/gui/text_box.png", 20, 20).margin(3, 3);
    public static final HFrameTexture TEXT_BOX_POINTING   = new HFrameTexture("textures/gui/text_box_pointing.png", 30, 20).margin(6, 3);
    public static final HFrameTexture SLIDE_BOX           = new HFrameTexture("textures/gui/slide_box.png", 30, 20).margin(3, 9);
    public static final HFrameTexture SLIDE_BOX_POINTING  = new HFrameTexture("textures/gui/slide_box_pointing.png", 30, 20).margin(6, 9);
    public static final HFrameTexture ACTION_BAR          = new HFrameTexture("textures/gui/action_frame.png", 64, 30).margin(4, 32);

    public final Texture texture;
    public final int left, right;
    public final int width;

    private HFrameTexture(Texture texture, int left, int right, int width) {
        this.texture = texture;
        this.left = left;
        this.right = right;
        this.width = width;
    }

    public HFrameTexture(ResourceLocation texture, int sizeX, int sizeY) {
        this(new Texture(texture, sizeX, sizeY), 0, 0, sizeX);
    }

    public HFrameTexture(String texture, int sizeX, int sizeY) {
        this(new Texture(NeoBots.rl(texture), sizeX, sizeY), 0, 0, sizeX);
    }

    public HFrameTexture margin(int left, int right) {
        return new HFrameTexture(texture, left, right, width);
    }

    public HFrameTexture margin(int side) {
        return new HFrameTexture(texture, side, side, width);
    }

    public HFrameTexture resize(int width) {
        return new HFrameTexture(texture, left, right, width);
    }

    public HFrameTexture tiled() {
        return new HFrameTexture(texture.tiled(), left, right, width);
    }

    @Override
    public void draw(GuiGraphics g, int x, int y) {
        int totalW = Math.max(this.width, left + right + 1);
        int h = texture.sizeY;
        int midSrcW = texture.sizeX - left - right;
        int midDstW = totalW - left - right;

        texture.region(0, 0, left, h).draw(g, x, y);
        texture.region(-right, 0, right, h).draw(g, x + totalW - right, y);
        texture.region(left, 0, midSrcW, h).resize(midDstW, h).draw(g, x + left, y);
    }

    public Drawer at(int x, int y, int width, boolean drawBeforeBg) {
        return resize(width).at(x, y, drawBeforeBg);
    }

    public Drawer around(int innerX, int innerY, int innerW, int padY, boolean drawBeforeBg) {
        return resize(innerW + left + right).at(innerX - left, innerY - padY, drawBeforeBg);
    }
}