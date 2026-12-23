package com.example.tensuraagriculture;

import com.blakebr0.cucumber.energy.DynamicEnergyStorage;
import com.blakebr0.mysticalagriculture.api.machine.IUpgradeableMachine;
import com.blakebr0.mysticalagriculture.api.machine.MachineUpgradeTier;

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

    /**
     * Keeps the energy buffer at the right capacity every tick. MA only
     * recalculates when its tier enum changes — but Magicium reports
     * AWAKENED_SUPREMIUM, so swapping Magicium for a plain Awakened
     * upgrade leaves our 960k capacity stuck until reload. Enforce the
     * correct value (Magicium's, or MA's tier-based one) every tick.
     */
    public static void syncFuelCapacity(IUpgradeableMachine machine,
            DynamicEnergyStorage energy) {
        if (hasMagiciumUpgrade(machine)) {
            energy.setMaxEnergyStorage(FUEL_CAPACITY);
            return;
        }
        MachineUpgradeTier tier = machine.getMachineTier();
        if (tier == null) {
            energy.resetMaxEnergyStorage();
        } else {
            // All five machines use 80000 as MA's base fuel capacity.
            energy.setMaxEnergyStorage(
                    (int) (80_000.0 * tier.getFuelCapacityMultiplier()));
        }
    }
}
