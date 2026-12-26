package xyz.agmstudio.neobots.utils;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import xyz.agmstudio.neobots.robos.NeoBotEntity;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class NeoBotFakePlayer extends FakePlayer {
    public static final GameProfile DEFAULT_PROFILE = new GameProfile(
            UUID.nameUUIDFromBytes("create_neobots:bot_fake_player".getBytes(StandardCharsets.UTF_8)),
            "[NeoBot]"
    );

    public NeoBotFakePlayer(ServerLevel level) {
        super(level, DEFAULT_PROFILE);
        this.getAdvancements().stopListening();
    }

    public void syncFrom(NeoBotEntity bot) {
        this.moveTo(bot.getX(), bot.getY(), bot.getZ(), bot.getYRot(), bot.getXRot());
        this.setYHeadRot(bot.getYHeadRot());
        this.setItemInHand(InteractionHand.MAIN_HAND, bot.getMainHandItem().copy());
        this.setItemInHand(InteractionHand.OFF_HAND, bot.getOffhandItem().copy());
    }

    public void syncTo(NeoBotEntity bot) {
        ItemStack main = this.getMainHandItem();
        ItemStack off = this.getOffhandItem();

        bot.setItemSlot(EquipmentSlot.MAINHAND, main.isEmpty() ? ItemStack.EMPTY : main.copy());
        bot.setItemSlot(EquipmentSlot.OFFHAND, off.isEmpty() ? ItemStack.EMPTY : off.copy());

        this.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        this.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

        // Drain anything vanilla/mods inserted into the FakePlayer's inventory (e.g. empty buckets)
        Inventory fakeInv = this.getInventory();
        InvWrapper botInv = new InvWrapper(bot.getInventory());
        for (int i = 0; i < fakeInv.getContainerSize(); i++) {
            ItemStack extra = fakeInv.getItem(i);
            if (extra.isEmpty()) continue;
            fakeInv.setItem(i, ItemStack.EMPTY);

            ItemStack remainder = ItemHandlerHelper.insertItem(botInv, extra, false);
            if (!remainder.isEmpty()) {
                bot.spawnAtLocation(remainder);
            }
        }
    }
}