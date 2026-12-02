package com.scarasol.zombiekit.client;

import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.entity.mechanics.HeavyMachineGunEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Mod.EventBusSubscriber(modid = ZombieKitMod.MODID, value = Dist.CLIENT)
public class HeavyMachineGunRecoil {
    private static final List<RecoilAnimation> animations = new ArrayList<>();
    private static LocalPlayer rider;
    private static HeavyMachineGunEntity vehicle;

    public static void onFire(HeavyMachineGunEntity heavyMachineGun) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.getVehicle() != heavyMachineGun || heavyMachineGun.getFirstPassenger() != player)
            return;
        if (rider != player || vehicle != heavyMachineGun) {
            animations.clear();
            rider = player;
            vehicle = heavyMachineGun;
        }
        animations.add(new RecoilAnimation(
                Mth.nextFloat(player.getRandom(), -1.2f, 1.2f),
                Mth.nextFloat(player.getRandom(), -1.5f, -0.75f)));
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START)
            return;
        Minecraft minecraft = Minecraft.getInstance();
        if (rider == null || rider != minecraft.player || vehicle != rider.getVehicle() || vehicle.getFirstPassenger() != rider || !rider.isAlive() || !vehicle.isAlive() || minecraft.isPaused()) {
            animations.clear();
            rider = null;
            vehicle = null;
            return;
        }
        if (animations.isEmpty())
            return;

        long time = System.nanoTime();
        float yaw = 0;
        float pitch = 0;
        Iterator<RecoilAnimation> iterator = animations.iterator();
        while (iterator.hasNext()) {
            RecoilAnimation animation = iterator.next();
            float elapsed = (time - animation.startTime) / 1_000_000f;
            float progress = recoilProgress(elapsed);
            float delta = progress - animation.progress;
            yaw += animation.yaw * delta;
            pitch += animation.pitch * delta;
            animation.progress = progress;
            if (elapsed >= 160)
                iterator.remove();
        }

        float oldYaw = rider.getYRot();
        float oldPitch = rider.getXRot();
        rider.setYRot(oldYaw + yaw);
        rider.setXRot(oldPitch + pitch);
        rider.yRotO += rider.getYRot() - oldYaw;
        rider.xRotO += rider.getXRot() - oldPitch;
    }

    private static float recoilProgress(float time) {
        // Brief overshoot followed by a smooth partial return.
        if (time < 45) {
            float progress = Mth.clamp(time / 45, 0, 1);
            return 1.35f * (1 - (1 - progress) * (1 - progress));
        }
        float progress = Mth.clamp((time - 45) / 115, 0, 1);
        return Mth.lerp(progress * progress * (3 - 2 * progress), 1.35f, 1f);
    }

    private static class RecoilAnimation {
        private final long startTime = System.nanoTime();
        private final float yaw;
        private final float pitch;
        private float progress;

        private RecoilAnimation(float yaw, float pitch) {
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }
}
