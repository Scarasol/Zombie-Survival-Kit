package com.scarasol.zombiekit.mixin.embeddium;

import com.scarasol.zombiekit.ZombieKitMod;
import me.jellysquid.mods.sodium.client.render.chunk.ShaderChunkRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** 为 Embeddium 的默认地形程序补上盔灯所需的材质和光照输出。 */
@Mixin(value = ShaderChunkRenderer.class, remap = false)
public class LampTerrainProgramMixin {
    @ModifyArg(method = "createShader", index = 1, at = @At(value = "INVOKE", target =
            "Lme/jellysquid/mods/sodium/client/gl/shader/ShaderLoader;loadShader(Lme/jellysquid/mods/sodium/client/gl/shader/ShaderType;Lnet/minecraft/resources/ResourceLocation;Lme/jellysquid/mods/sodium/client/gl/shader/ShaderConstants;)Lme/jellysquid/mods/sodium/client/gl/shader/GlShader;"))
    private ResourceLocation zombiekit$terrainProgram(ResourceLocation original) {
        return switch (original.toString()) {
            case "sodium:blocks/block_layer_opaque.vsh", "sodium:blocks/block_layer_opaque.fsh" ->
                    new ResourceLocation(ZombieKitMod.MODID, original.getPath());
            default -> original;
        };
    }
}
