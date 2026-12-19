package com.example.tensuraagriculture;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TensuraAgriculture.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MagiculeGrowthCoreBlockEntity>>
            MAGICULE_GROWTH_CORE = BLOCK_ENTITIES.register("magicule_growth_core",
                    () -> BlockEntityType.Builder.of(MagiculeGrowthCoreBlockEntity::new,
                            ModBlocks.MAGICULE_GROWTH_CORE.get()).build(null));

    public static void register(net.neoforged.bus.api.IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }
}
