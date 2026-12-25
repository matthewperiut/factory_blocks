package com.periut.factoryblocks.mixin;

import com.periut.factoryblocks.block.GiantTile;
import earth.terrarium.athena.api.client.models.AthenaQuad;
import earth.terrarium.athena.api.client.utils.AppearanceAndTintGetter;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.registry.Registries;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Athena's giant model mirrors the pattern at negative coordinates and reads rows bottom-up on the sides but
 * top-down on top, so no tile set looks right on all six faces. Replace the tile choice for our blocks only.
 */
@Pseudo
@Mixin(targets = "earth.terrarium.athena.impl.client.models.GiantBlockModel", remap = false)
public class GiantBlockModelMixin {
    @Inject(method = "getQuads", at = @At("HEAD"), cancellable = true)
    private void factoryBlocks$orient(AppearanceAndTintGetter level, BlockState state, BlockPos pos, Direction direction,
                                      CallbackInfoReturnable<List<AthenaQuad>> cir) {
        if ("factory_blocks".equals(Registries.BLOCK.getId(state.getBlock()).getNamespace())) {
            int tile = GiantTile.index(direction, pos.getX(), pos.getY(), pos.getZ());
            cir.setReturnValue(List.of(AthenaQuad.withSprite(tile)));
        }
    }
}
