package com.periut.factoryblocks;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;

public class FactorySound
{
    /** Defined in data/factory_blocks/block_sound_set/metal.json. */
    public static final ResourceKey<BlockSoundSet> FACTORY_BLOCKS = ResourceKey.create(Registries.BLOCK_SOUND_SET,
            Identifier.fromNamespaceAndPath(FactoryBlocksMod.MODID, "metal"));
}
