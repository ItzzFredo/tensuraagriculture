package com.example.tensuraagriculture;

import com.blakebr0.mysticalagriculture.api.machine.IUpgradeableMachine;

/**
 * Shared helpers for the Magicium machine upgrade. The upgrade item reports
 * {@code AWAKENED_SUPREMIUM} through MA's {@code IMachineUpgrade} API (the
 * tier enum is closed), so the tile entities see ordinary Awakened stats;
 * mixins call these helpers to substitute Magicium's better numbers whenever
 * the installed upgrade item is ours.
 */
public final class MagiciumUpgradeStats {
    /** Magicium machines store 12x the base fuel energy (Awakened: 7x). */
    public static final int FUEL_CAPACITY = 960_000;

    /** Magicium harvesters scan with addedRange 10 (Awakened: 6). */
    public static final int ADDED_RANGE = 10;

    private MagiciumUpgradeStats() {
    }

    /** True when the machine's upgrade slot holds our Magicium upgrade. */
    public static boolean hasMagiciumUpgrade(IUpgradeableMachine machine) {
        return Config.magiciumGearEnabled()
                && machine.getUpgradeInventory().getStackInSlot(0).getItem()
                        == ModItems.MAGICIUM_UPGRADE.get();
    }

    /**
     * Fuel usage multiplier applied on top of the Awakened result: Magicium
     * burns 2/3 of the fuel per tick at the same operation speed.
     */
    public static int fuelUsage(int awakenedResult) {
        return Math.max(1, awakenedResult * 2 / 3);
    }
}
