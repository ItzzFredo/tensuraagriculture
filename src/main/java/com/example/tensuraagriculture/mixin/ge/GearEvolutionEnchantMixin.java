package com.example.tensuraagriculture.mixin.ge;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.example.tensuraagriculture.EvolutionEnchants;

import dev.gearevo.gearevolution.handler.GearEquipPipeline;
import dev.gearevo.gearevolution.reconcile.GearSlotContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Gear Evolution's addon chains cannot declare engravings, so gear evolved
 * through them (our paxels, Agradditions paxels, silver farming tools) would
 * gain no enchantments. This applies Tensura's signature enchantments to the
 * evolved result, mirroring what Tensura's own gear_existence data grants.
 *
 * The mixin target only exists when Tensura Gear Evolution is installed; when
 * it is absent the mixin is skipped entirely.
 */
@Pseudo
@Mixin(value = GearEquipPipeline.class, remap = false)
public abstract class GearEvolutionEnchantMixin {

    @Inject(method = "completeEvolution", at = @At("RETURN"), remap = false)
    private static void tensuraagriculture$applySignatureEnchants(
            ServerPlayer player, ItemStack source, ItemStack target,
            GearSlotContext context, CallbackInfoReturnable<ItemStack> cir) {
        EvolutionEnchants.apply(player, cir.getReturnValue());
    }
}
