package com.example.tensuraagriculture.mixin.prodigy;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** Accessor for Artificer's furnace fuel-efficiency aura. */
@Mixin(AbstractFurnaceBlockEntity.class)
public interface AbstractFurnaceBlockEntityAccessor {
    @Accessor("litTime")
    int prodigy$getLitTime();

    @Accessor("litTime")
    void prodigy$setLitTime(int value);

    @Accessor("litDuration")
    int prodigy$getLitDuration();
}
