package com.scarasol.zombiekit.init;

import com.google.common.collect.Maps;
import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.client.model.*;
import com.scarasol.zombiekit.item.armor.Camouflage;
import com.scarasol.zombiekit.item.armor.TacticalArmor;
import com.scarasol.zombiekit.item.armor.attachment.GhillieCape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD, value = {Dist.CLIENT})
public class ZombieKitModels {
    public static final Map<String, ModelPart> ARMOR_MAP = Maps.newHashMap(Map.of(
            "head", new ModelPart(Collections.emptyList(), Collections.emptyMap()),
            "hat", new ModelPart(Collections.emptyList(), Collections.emptyMap()),
            "body", new ModelPart(Collections.emptyList(), Collections.emptyMap()),
            "right_arm", new ModelPart(Collections.emptyList(), Collections.emptyMap()),
            "left_arm", new ModelPart(Collections.emptyList(), Collections.emptyMap()),
            "right_leg", new ModelPart(Collections.emptyList(), Collections.emptyMap()),
            "left_leg", new ModelPart(Collections.emptyList(), Collections.emptyMap())
    ));

    @SubscribeEvent
    public static void registerItemModelProperties(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ResourceLocation camouflage = new ResourceLocation(ZombieKitMod.MODID, "camouflage");
            for (RegistryObject<Item> entry : ZombieKitItems.REGISTRY.getEntries()) {
                if (entry.get() instanceof TacticalArmor armor) {
                    ItemProperties.register(armor, camouflage, (stack, level, holder, seed) -> Camouflage.of(stack).ordinal() / 8f);
                }
            }
            ItemProperties.register(ZombieKitItems.GHILLIE_CAPE.get(), new ResourceLocation(ZombieKitMod.MODID, "smeared"),
                    (stack, level, holder, seed) -> GhillieCape.isSmeared(stack) ? 1 : 0);
        });
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(WrenchModel.LAYER_LOCATION, WrenchModel::createBodyLayer);
        event.registerLayerDefinition(BombSuitModel.LAYER_LOCATION, BombSuitModel::createBodyLayer);
        event.registerLayerDefinition(DroneModel.LAYER_LOCATION, DroneModel::createBodyLayer);
        event.registerLayerDefinition(ExoSuitModel.LAYER_LOCATION, ExoSuitModel::createBodyLayer);
        event.registerLayerDefinition(UVlampModel.LAYER_LOCATION, UVlampModel::createBodyLayer);
        event.registerLayerDefinition(FlaresModel.LAYER_LOCATION, FlaresModel::createBodyLayer);
        event.registerLayerDefinition(SkiingSuitModel.LAYER_LOCATION, SkiingSuitModel::createBodyLayer);
    }
    
    public static HumanoidModel<LivingEntity> getDefaultArmorModel(EquipmentSlot equipmentSlot, AbstractArmorModel<Entity> entityModel) {
        Map<String, ModelPart> map = getArmorMap();

        switch (equipmentSlot){
            case HEAD -> map.put("head", entityModel.Head);
            case CHEST -> {
                map.put("body", entityModel.Body);
                map.put("right_arm", entityModel.RightArm);
                map.put("left_arm", entityModel.LeftArm);
            }
            case LEGS -> {
                map.put("right_leg", entityModel.RightLeg);
                map.put("left_leg", entityModel.LeftLeg);
            }
            default -> {
                map.put("right_leg", entityModel.RightShoes);
                map.put("left_leg", entityModel.LeftShoes);
            }
        }
        
        return new HumanoidModel<>(new ModelPart(Collections.emptyList(), Map.copyOf(map)));
    }

    public static Map<String, ModelPart> getArmorMap() {
        return Maps.newHashMap(ARMOR_MAP);
    }

    public static HumanoidModel<LivingEntity> getEmptyArmorModel() {
        return new HumanoidModel<>(new ModelPart(Collections.emptyList(), Map.copyOf(getArmorMap())));
    }

}
