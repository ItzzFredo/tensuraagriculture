package com.example.tensuraagriculture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Internal magicule buffer for the Magicule Growth Core. */
public class MagiculeGrowthCoreBlockEntity extends BlockEntity {
    private double buffer;

    public MagiculeGrowthCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MAGICULE_GROWTH_CORE.get(), pos, state);
    }

    public double getBuffer() {
        return buffer;
    }

    public void setBuffer(double buffer) {
        this.buffer = Math.max(0.0, Math.min(Config.growthCoreBufferSize(), buffer));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putDouble("buffer", buffer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        buffer = tag.getDouble("buffer");
    }
}
