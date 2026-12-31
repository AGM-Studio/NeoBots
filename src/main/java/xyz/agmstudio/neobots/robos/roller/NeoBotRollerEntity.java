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
    public static final NeoEntityDataAccessor<Integer> HAND_ACTION =
            new NeoEntityDataAccessor<>(NeoBotRollerEntity.class, EntityDataSerializers.INT);
    public static final NeoEntityDataAccessor<Integer> MAIN_HAND_SLOT =
            new NeoEntityDataAccessor<>(NeoBotRollerEntity.class, EntityDataSerializers.INT);

    public static final int ACTION_NONE       = 0;
    public static final int ACTION_BREAKING   = 1;
    public static final int ACTION_SEARCHING  = 2;

    public static final byte ANIM_INTERACT    = 0;
    public static final byte ANIM_ATTACK      = 1;
    public static final byte ANIM_SEARCH_SPIN = 2;
    public static final byte ANIM_SHRUG       = 3;

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState crashAnimationState = new AnimationState();
    public final AnimationState shutdownAnimationState = new AnimationState();
    public final AnimationState turnonAnimationState = new AnimationState();
    public final AnimationState breakAnimationState = new AnimationState();
    public final AnimationState placeAnimationState = new AnimationState();
    public final AnimationState attackAnimationState = new AnimationState();
    public final AnimationState searchSpinAnimationState = new AnimationState();
    public final AnimationState shrugAnimationState = new AnimationState();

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
        HAND_ACTION.build(builder, ACTION_NONE);
        MAIN_HAND_SLOT.build(builder, 0);
    }

    @Override public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (HAND_ACTION.getAccessor().equals(key) && level().isClientSide) {
            int action = HAND_ACTION.get(this);
            if (action == ACTION_BREAKING) breakAnimationState.startIfStopped(tickCount);
            else breakAnimationState.stop();
        }
    }

    @Override public void handleBotAnimation(byte id) {
        switch (id) {
            case ANIM_INTERACT    -> placeAnimationState.start(tickCount);
            case ANIM_ATTACK      -> attackAnimationState.start(tickCount);
            case ANIM_SEARCH_SPIN -> searchSpinAnimationState.start(tickCount);
            case ANIM_SHRUG       -> shrugAnimationState.start(tickCount);
        }
    }

    @Override public void setBreaking(boolean breaking) {
        if (!level().isClientSide) HAND_ACTION.set(this, breaking ? ACTION_BREAKING : ACTION_NONE);
    }
    @Override public void triggerInteractAnimation() { sendAnimation(ANIM_INTERACT); }
    @Override public void triggerAttackAnimation()   { sendAnimation(ANIM_ATTACK); }
    public void triggerSearchSpin()                  { sendAnimation(ANIM_SEARCH_SPIN); }
    public void triggerShrug()                       { sendAnimation(ANIM_SHRUG); }

    public boolean isSearching() {
        return HAND_ACTION.get(this) == ACTION_SEARCHING;
    }
    public void setSearching(boolean searching) {
        if (!level().isClientSide) HAND_ACTION.set(this, searching ? ACTION_SEARCHING : ACTION_NONE);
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