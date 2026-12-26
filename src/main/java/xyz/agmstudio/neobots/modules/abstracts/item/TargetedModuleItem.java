package xyz.agmstudio.neobots.modules.abstracts.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleBlockPosData;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleData;
import xyz.agmstudio.neobots.modules.abstracts.task.ModuleTask;

public abstract class TargetedModuleItem<D extends ModuleBlockPosData, T extends ModuleTask<D>> extends ModuleItem<D, T> {
    public TargetedModuleItem(String key, Properties properties, ModuleTask.Gen<D, T> taskGenerator, ModuleData.Gen<D> dataGenerator) {
        this(key, properties, taskGenerator, dataGenerator, 1);
    }
    public TargetedModuleItem(String key, Properties properties, ModuleTask.Gen<D, T> taskGenerator, ModuleData.Gen<D> dataGenerator, int lines) {
        super(key, properties, taskGenerator, dataGenerator, lines);
    }

    public boolean isValidTarget(@NotNull UseOnContext ctx,@NotNull BlockPos pos) {
        return true;
    }
    public BlockPos adjustBlockPos(@NotNull UseOnContext ctx,@NotNull  BlockPos pos) {
        return pos;
    }
    protected Component getTargetSetMessage() {
        return Component.translatable("module.create_neobots.abstract.target_set").withStyle(ChatFormatting.GREEN);
    }
    protected Component getInvalidTargetMessage() {
        return Component.translatable("module.create_neobots.abstract.invalid_target").withStyle(ChatFormatting.RED);
    }

    @Override public @NotNull InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide || !(ctx.getPlayer() instanceof ServerPlayer player))
            return InteractionResult.SUCCESS;

        BlockPos pos = adjustBlockPos(ctx, ctx.getClickedPos());
        if (!isValidTarget(ctx, pos)) {
            player.displayClientMessage(getInvalidTargetMessage(), true);
            return InteractionResult.PASS;
        }

        D data = getData(level, ctx.getItemInHand());
        data.setTarget(pos, level.dimension(), ctx.getClickedFace());
        data.setDynamic(false);
        data.save();

        player.displayClientMessage(getTargetSetMessage(), true);
        return InteractionResult.CONSUME;
    }

    public boolean supportsDynamicTarget() {
        return getTier() == ModuleTier.BRASS;
    }

    @Override public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (supportsDynamicTarget()) {
                if (!level.isClientSide) {
                    D data = getData(level, stack);
                    data.setTarget(null, level.dimension());
                    boolean next = !data.isDynamic();
                    data.setDynamic(next);
                    data.save();
                    player.displayClientMessage(Component.translatable(
                            next ? "module.create_neobots.abstract.dynamic_on" : "module.create_neobots.abstract.dynamic_off"
                    ).withStyle(next ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.YELLOW), true);
                }
            } else {
                if (!level.isClientSide) {
                    D data = getData(level, stack);
                    data.setTarget(null, level.dimension());
                    data.save();
                    player.displayClientMessage(Component.translatable("module.create_neobots.abstract.target_cleared").withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }
}