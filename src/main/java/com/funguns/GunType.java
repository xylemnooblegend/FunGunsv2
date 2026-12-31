package com.funguns;

public enum GunType {
    // magazine, ticks between shots, damage, range, reload ticks, recoil
    SCAR(30, 3, 5.0F, 64, 40, 0.07F),
    AK(30, 4, 7.0F, 64, 50, 0.12F),
    FLAME(200, 1, 3.0F, 7, 60, 0.015F),
    FREEZE(1, 1, 4.0F, 24, 200, 0.12F),
    BLASTER(30, 5, 7.0F, 48, 40, 0.08F),
    EXOGUN(20, 8, 10.0F, 64, 34, 0.14F);

    final int mag, delay, range, reload;
    final float damage, recoil;

    GunType(int mag, int delay, float damage, int range, int reload, float recoil) {
        this.mag = mag;
        this.delay = delay;
        this.damage = damage;
        this.range = range;
        this.reload = reload;
        this.recoil = recoil;
    }
}
