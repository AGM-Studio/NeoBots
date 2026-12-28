package xyz.agmstudio.neobots.modules.abstracts.client;

import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;
import xyz.agmstudio.neobots.modules.abstracts.data.ModuleBlockPosData;
import xyz.agmstudio.neobots.modules.abstracts.item.TargetedModuleItem;

public final class ModuleTargetVisualizer {
    private static final String OUTLINE_KEY = "neobots_module_target";

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null || mc.isPaused()) return;

        TargetedModuleItem<?, ?> module;
        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof TargetedModuleItem<?, ?> m) module = m;
        else if (player.getOffhandItem().getItem() instanceof TargetedModuleItem<?, ?> m) {
            held = player.getOffhandItem();
            module = m;
        } else return;

        ModuleBlockPosData data = module.getData(level, held);
        if (data.isDynamic()) return;
        BlockPos pos = data.getTarget();
        if (pos == null || !data.isSameDimension(level.dimension())) return;
        if (pos.distSqr(player.blockPosition()) > 64 * 64) return;

        int color = module.getHighlightColor();
        VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
        AABB bounds = shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos);

        Outliner.getInstance().showAABB(OUTLINE_KEY, bounds)
                .colored(color)
                .lineWidth(1.0F / 16.0F);

        if (level.random.nextInt(3) == 0) {
            float r = ((color >> 16) & 0xFF) / 255.0F;
            float g = ((color >> 8) & 0xFF) / 255.0F;
            float b = (color & 0xFF) / 255.0F;
            DustParticleOptions dust = new DustParticleOptions(new Vector3f(r, g, b), 0.75F);

            double px = bounds.minX + level.random.nextDouble() * bounds.getXsize();
            double py = bounds.minY + level.random.nextDouble() * bounds.getYsize();
            double pz = bounds.minZ + level.random.nextDouble() * bounds.getZsize();
            level.addParticle(dust, px, py, pz, 0.0, 0.015, 0.0);
        }
    }
}