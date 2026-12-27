package xyz.agmstudio.neobots.robos;

public interface NeoIMainHanded {
    int getMainHand();
    void setMainHand(int slot);

    void setBreaking(boolean breaking);
    void triggerInteractAnimation();
    void triggerAttackAnimation();
}