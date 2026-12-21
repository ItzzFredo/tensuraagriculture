package com.example.tensuraagriculture.mixin.machine;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.blakebr0.mysticalagriculture.api.machine.IUpgradeableMachine;
import com.blakebr0.mysticalagriculture.tileentity.SouliumSpawnerTileEntity;
import com.example.tensuraagriculture.MagiciumUpgradeStats;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Magicium upgrade stats for the Soulium Spawner (see EssenceFurnaceUpgradeMixin). */
@Mixin(value = SouliumSpawnerTileEntity.class, remap = false)
public abstract class SouliumSpawnerUpgradeMixin {

    @Inject(method = "getFuelUsage", at = @At("RETURN"), cancellable = true, remap = false)
    private void tensuraagriculture$magiciumFuelUsage(CallbackInfoReturnable<Integer> cir) {
        if (MagiciumUpgradeStats.hasMagiciumUpgrade((IUpgradeableMachine) (Object) this)) {
            cir.setReturnValue(MagiciumUpgradeStats.fuelUsage(cir.getReturnValue()));
        }
    }

    @Inject(method = "tick", at = @At("RETURN"), remap = false)
    private static void tensuraagriculture$magiciumFuelCapacity(Level level, BlockPos pos,
            BlockState state, SouliumSpawnerTileEntity te, CallbackInfo ci) {
        if (MagiciumUpgradeStats.hasMagiciumUpgrade(te)) {
            te.getEnergy().setMaxEnergyStorage(MagiciumUpgradeStats.FUEL_CAPACITY);
        }
    }
}
