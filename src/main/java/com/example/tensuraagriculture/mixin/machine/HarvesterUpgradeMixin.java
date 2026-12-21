package com.example.tensuraagriculture.mixin.machine;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.blakebr0.mysticalagriculture.api.machine.IUpgradeableMachine;
import com.blakebr0.mysticalagriculture.api.machine.MachineUpgradeTier;
import com.blakebr0.mysticalagriculture.tileentity.HarvesterTileEntity;
import com.example.tensuraagriculture.MagiciumUpgradeStats;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Magicium upgrade stats for the Harvester: 2/3 fuel usage, larger energy
 * buffer, and a wider scan range (addedRange 10 vs Awakened's 6).
 */
@Mixin(value = HarvesterTileEntity.class, remap = false)
public abstract class HarvesterUpgradeMixin {

    @Inject(method = "getFuelUsage", at = @At("RETURN"), cancellable = true, remap = false)
    private void tensuraagriculture$magiciumFuelUsage(CallbackInfoReturnable<Integer> cir) {
        if (MagiciumUpgradeStats.hasMagiciumUpgrade((IUpgradeableMachine) (Object) this)) {
            cir.setReturnValue(MagiciumUpgradeStats.fuelUsage(cir.getReturnValue()));
        }
    }

    @Inject(method = "tick", at = @At("RETURN"), remap = false)
    private static void tensuraagriculture$magiciumFuelCapacity(Level level, BlockPos pos,
            BlockState state, HarvesterTileEntity te, CallbackInfo ci) {
        if (MagiciumUpgradeStats.hasMagiciumUpgrade(te)) {
            te.getEnergy().setMaxEnergyStorage(MagiciumUpgradeStats.FUEL_CAPACITY);
        }
    }

    /**
     * findNextPosition computes range = 1 + tier.getAddedRange(). With the
     * Magicium upgrade installed (which reports AWAKENED_SUPREMIUM), return
     * Magicium's larger addedRange instead.
     */
    @org.spongepowered.asm.mixin.injection.Redirect(
            method = "findNextPosition",
            at = @At(value = "INVOKE",
                    target = "Lcom/blakebr0/mysticalagriculture/api/machine/MachineUpgradeTier;getAddedRange()I"),
            remap = false)
    private int tensuraagriculture$magiciumRange(MachineUpgradeTier tier) {
        if (MagiciumUpgradeStats.hasMagiciumUpgrade((IUpgradeableMachine) (Object) this)) {
            return MagiciumUpgradeStats.ADDED_RANGE;
        }
        return tier.getAddedRange();
    }
}
