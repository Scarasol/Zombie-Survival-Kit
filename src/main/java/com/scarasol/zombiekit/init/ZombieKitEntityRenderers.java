package com.scarasol.zombiekit.init;

import com.scarasol.zombiekit.block.entity.MortarRackBlockEntity;
import com.scarasol.zombiekit.block.entity.GeneratorBlockEntity;
import com.scarasol.zombiekit.client.model.ZombieKitGeoBlockModel;
import com.scarasol.zombiekit.client.renderer.*;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ZombieKitEntityRenderers {
    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ZombieKitEntities.MOLOTOV_COCKTAIL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.POTION_JAR.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.BILE_JAR.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.LANDMINE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.FIRECRACKER.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.WRENCH.get(), WrenchRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.FLARES.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.FLARE_GUN.get(), FlareGunRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.DRONE.get(), DroneRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.HEAVY_MACHINE_GUN_AMMO.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.HEAVY_MACHINE_GUN.get(), HeavyMachineGunRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.UV_LAMP.get(), UvLampRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.MORTAR_SHELL.get(), MortarShellRenderer::new);
        event.registerEntityRenderer(ZombieKitEntities.MORTAR.get(), MortarRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<MortarRackBlockEntity>)ZombieKitBlockEntities.MORTAR_RACK.get(), context -> new ZombieKitGeoBlockRenderer<>(new ZombieKitGeoBlockModel<>()));
        event.registerBlockEntityRenderer((BlockEntityType<GeneratorBlockEntity>)ZombieKitBlockEntities.GENERATOR.get(), context -> new ZombieKitGeoBlockRenderer<>(new ZombieKitGeoBlockModel<>()));



    }

}
