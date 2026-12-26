package xyz.agmstudio.neobots.robos.roller;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class NeoBotItemInHandLayer<B extends NeoBotRollerEntity, M extends NeoBotRollerModel<B>> extends ItemInHandLayer<B, M> {
    private static final float ITEM_SCALE = 0.55F;

    private final ItemInHandRenderer itemRenderer;

    public NeoBotItemInHandLayer(RenderLayerParent<B, M> parent, ItemInHandRenderer itemRenderer) {
        super(parent, itemRenderer);
        this.itemRenderer = itemRenderer;
    }

    @Override
    protected void renderArmWithItem(
            LivingEntity entity,
            ItemStack stack,
            ItemDisplayContext displayContext,
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {
        if (stack.isEmpty()) return;

        poseStack.pushPose();

        // 1. Move & rotate into the hand's grip point (before scaling!)
        this.getParentModel().translateToHand(arm, poseStack);

        // 2. Align item orientation forward (same as vanilla ItemInHandLayer)
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));

        // 3. Scale the item down for the bot's proportions
        poseStack.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);

        boolean leftHand = arm == HumanoidArm.LEFT;
        this.itemRenderer.renderItem(entity, stack, displayContext, leftHand, poseStack, buffer, packedLight);

        poseStack.popPose();
    }
}