package xyz.agmstudio.neobots.robos.roller;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.robos.NeoBotEntity;
import xyz.agmstudio.neobots.robos.NeoIMainHanded;
import xyz.agmstudio.neobots.utils.NeoEntityDataAccessor;

public abstract class NeoBotRollerEntity extends NeoBotEntity implements NeoIMainHanded {
    public static final NeoEntityDataAccessor<Integer> MAIN_HAND_SLOT =
            new NeoEntityDataAccessor<>(NeoBotRollerEntity.class, EntityDataSerializers.INT);

public abstract class NeoBotRollerEntity extends NeoBotEntity {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState crashAnimationState = new AnimationState();
    public final AnimationState shutdownAnimationState = new AnimationState();
    public final AnimationState turnonAnimationState = new AnimationState();
    protected int animTick = 0;

    protected State botState = null;
    protected State oldState = null;
    protected boolean turningOn = false;

    protected double oldWheelRot = 0;
    protected double wheelRot = 0;
    private double prevWheelX = 0;
    private double prevWheelZ = 0;


    @Override public int getMainHand() {
        return MAIN_HAND_SLOT.get(this);
    }
    @Override public void setMainHand(int slot) {
        int clamped = Math.min(getInventoryCapacity() - 1, Math.max(0, slot));
        MAIN_HAND_SLOT.set(this, clamped);
    }

    @Override public @NotNull ItemStack getItemBySlot(@NotNull EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) return getInventory().getItem(getMainHand());
        return super.getItemBySlot(slot);
    }
    @Override public void setItemSlot(@NotNull EquipmentSlot slot, @NotNull ItemStack stack) {
        if (slot == EquipmentSlot.MAINHAND) {
            getInventory().setItem(getMainHand(), stack);
            return;
        }
        super.setItemSlot(slot, stack);
    }

    @Override protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        MAIN_HAND_SLOT.build(builder, 0);
    }

    public int getAnimTick() {
        return animTick;
    }
    public double getOldWheelRot() {
        return oldWheelRot;
    }
    public double getWheelRot() {
        return wheelRot;
    }
    public State getBotState() {
        return botState;
    }
    public State getOldState() {
        return oldState;
    }
    public boolean isTurningOn() {
        return turningOn;
    }

    public NeoBotRollerEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    private void calculateWheelRotation() {
        oldWheelRot = wheelRot;
        float yawRad = (float) Math.toRadians(getYRot());
        double dx = (getX() - prevWheelX) * (-Math.sin(yawRad));
        double dz = (getZ() - prevWheelZ) * ( Math.cos(yawRad));

        wheelRot += (dx + dz) * 2;
        wheelRot %= Math.PI * 2;

        prevWheelX = getX();
        prevWheelZ = getZ();
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            calculateWheelRotation();
            if (animTick > 0) animTick--;
            if (turningOn && animTick <= 0) turningOn = false;
            if (botState == State.RUNNING && animTick <= 0) {
                idleAnimationState.start(this.tickCount);
                animTick = 40;
            }
        }
    }

    public void handleStateAnimation(State state) {
        if (state == botState) return;
        this.oldState = botState;
        this.botState = state;
        idleAnimationState.stop();
        crashAnimationState.stop();
        shutdownAnimationState.stop();
        turnonAnimationState.stop();

        AnimationState animation = null;
        switch (state) {
            case NO_CHARGE, STOPPED, LOADING -> {
                animTick = 20;
                animation = shutdownAnimationState;
            }
            case CRASHED -> {
                animTick = 50;
                animation = crashAnimationState;
            }
            case RUNNING -> {
                animTick = 20;
                turningOn = true;
                animation = turnonAnimationState;
                if (!level().isClientSide) addCooldownTicks(20);
            }
        }

        if (animation == null) return;
        animation.start(tickCount);
        if (oldState == null || oldState == State.LOADING) {
            animation.fastForward(animTick - 1, 1.0f);
            animTick = 0;
        }
    }
}