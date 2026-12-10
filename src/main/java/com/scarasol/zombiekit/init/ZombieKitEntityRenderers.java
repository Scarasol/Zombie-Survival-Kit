package com.scarasol.zombiekit.init;

import com.scarasol.zombiekit.block.entity.MortarRackBlockEntity;
import com.scarasol.zombiekit.block.entity.GeneratorBlockEntity;
import com.scarasol.zombiekit.block.entity.UltraWidebandRadarBlockEntity;
import com.scarasol.zombiekit.client.model.ZombieKitGeoBlockModel;
import com.scarasol.zombiekit.client.renderer.*;
import com.scarasol.zombiekit.item.armor.attachment.GhillieCape;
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
        event.registerBlockEntityRenderer(ZombieKitBlockEntities.ELECTROLYZER.get(), context -> new ElectrolyzerRenderer());
        event.registerBlockEntityRenderer((BlockEntityType<UltraWidebandRadarBlockEntity>) ZombieKitBlockEntities.ULTRA_WIDEBAND_RADAR.get(), context -> new UltraWidebandRadarRenderer());
        registerWornAttachmentRenderers();
    }

    private static void registerWornAttachmentRenderers() {
        WornAttachmentRenderer.register(ZombieKitItems.RIOT_VISOR.get(), "riot_faceguard", "guards/riot/guards");
        WornAttachmentRenderer.register(ZombieKitItems.RIOT_ARM_GUARD.get(), "riot_upper_guard", "guards/riot/guards");
        WornAttachmentRenderer.register(ZombieKitItems.RIOT_LEG_GUARD.get(), "riot_lower_guard", "guards/riot/guards");
        WornAttachmentRenderer.register(ZombieKitItems.HELMET_FLASHLIGHT.get(), "riot_suit_flashlight", "head/helmet_lamp/guards");
        WornAttachmentRenderer.register(ZombieKitItems.HALF_RESPIRATOR.get(), "half_respirator", "head/half_respirator/half_respirator");
        WornAttachmentRenderer.register(ZombieKitItems.NIGHT_OPTIC.get(), "binocular_night_vision", "head/night_optic/binocular_night_vision");
        WornAttachmentRenderer.register(ZombieKitItems.THERMAL_OPTIC.get(), "biocular_thermal_imager", "head/thermal_optic/biocular_thermal_imager");
        WornAttachmentRenderer.register(ZombieKitItems.PLATE_CARRIER.get(), "tactical_vest", "clothing/uniform");
        WornAttachmentRenderer.register(ZombieKitItems.MAGAZINE_TORSO_GUARD.get(), "magazine_torso_guard", "guards/magazine/magazine_torso_guard");
        WornAttachmentRenderer.register(ZombieKitItems.MAGAZINE_UPPER_GUARD.get(), "magazine_upper_guard", "guards/magazine/magazine_upper_guard");
        WornAttachmentRenderer.register(ZombieKitItems.MAGAZINE_LOWER_GUARD.get(), "magazine_lower_guard", "guards/magazine/magazine_lower_guard");
        WornAttachmentRenderer.register(ZombieKitItems.LEATHER_TORSO_GUARD.get(), "leather_torso_guard", "guards/leather/leather_torso_guard");
        WornAttachmentRenderer.register(ZombieKitItems.LEATHER_UPPER_GUARD.get(), "leather_upper_guard", "guards/leather/leather_upper_guard");
        WornAttachmentRenderer.register(ZombieKitItems.LEATHER_LOWER_GUARD.get(), "leather_lower_guard", "guards/leather/leather_lower_guard");
        WornAttachmentRenderer.register(ZombieKitItems.SPORTS_FACEGUARD.get(), "sports_faceguard", "guards/sports/sports_faceguard");
        WornAttachmentRenderer.register(ZombieKitItems.SPORTS_TORSO_GUARD.get(), "sports_torso_guard", "guards/sports/sports_torso_guard");
        WornAttachmentRenderer.register(ZombieKitItems.SPORTS_UPPER_GUARD.get(), "sports_upper_guard", "guards/sports/sports_upper_guard");
        WornAttachmentRenderer.register(ZombieKitItems.SPORTS_LOWER_GUARD.get(), "sports_lower_guard", "guards/sports/sports_lower_guard");
        WornAttachmentRenderer.register(ZombieKitItems.RIOT_SUIT_TORSO_GUARD.get(), "riot_suit_torso_guard", "guards/riot/riot_torso");
        WornAttachmentRenderer.register(ZombieKitItems.CORRECTIONS_STAB_VEST.get(), "corrections_stab_vest", "clothing/corrections_stab_vest");
        WornAttachmentRenderer.register(ZombieKitItems.GHILLIE_CAPE.get(), (ctx, entry) -> {
            String model = GhillieCape.isSmeared(entry.stack()) ? "ghillie_cape_rotten" : "ghillie_cape";
            WornAttachmentRenderer.draw(ctx, model, "clothing/" + model, null);
        });
    }
}
