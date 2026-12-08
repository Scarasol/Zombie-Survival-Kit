package com.scarasol.zombiekit.client.renderer.electric;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.network.ElectricArcPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = ZombieKitMod.MODID, value = Dist.CLIENT)
public final class ElectricArcRenderer {
    private static final double HOP_DELAY = 1.05;
    private static final double LIFETIME = 8.2;
    private static final int MAX_CHAINS = 32;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Deque<Discharge> ACTIVE = new ArrayDeque<>();
    // Custom particles such as dummy damage numbers also flush the shared entity buffer.
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new BufferBuilder(65536));

    private record Hop(ArcShape leader) {}
    private record Discharge(ElectricArcPacket packet, double time, Hop[] hops) {}

    private ElectricArcRenderer() {}

    public static void accept(ElectricArcPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) return;
        List<ElectricArcPacket.Node> nodes = packet.nodes();
        Hop[] hops = new Hop[nodes.size() - 1];
        for (int i = 0; i < hops.length; i++) {
            ElectricArcPacket.Node node = nodes.get(i + 1);
            double length = nodes.get(node.parent()).position().distanceTo(node.position());
            long seed = packet.seed() + 7919L * i;
            hops[i] = new Hop(new ArcShape(seed, length));
        }
        while (ACTIVE.size() >= MAX_CHAINS) ACTIVE.removeFirst();
        ACTIVE.addLast(new Discharge(packet, level.getGameTime() + mc.getFrameTime(), hops));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        float partial = event.getPartialTick();
        double now = level.getGameTime() + partial;
        ACTIVE.removeIf(arc -> now - arc.time() > LIFETIME + (arc.hops().length - 1) * HOP_DELAY
                || !level.dimension().location().equals(arc.packet().dimension()));
        if (ACTIVE.isEmpty()) return;
        Vec3 camera = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        VertexConsumer out = BUFFERS.getBuffer(ArcRibbon.TYPE);
        for (Discharge arc : ACTIVE) {
            List<ElectricArcPacket.Node> nodes = arc.packet().nodes();
            for (int i = 0; i < arc.hops().length; i++) {
                ElectricArcPacket.Node node = nodes.get(i + 1);
                Vec3 from = anchor(level, nodes.get(node.parent()), camera, partial);
                Vec3 to = anchor(level, node, camera, partial);
                double age = now - arc.time() - i * HOP_DELAY;
                if (age >= 0 && age < LIFETIME) drawHop(out, pose, arc.hops()[i], from, to, age);
            }
        }
        BUFFERS.endBatch(ArcRibbon.TYPE);
    }

    private static Vec3 anchor(ClientLevel level, ElectricArcPacket.Node node, Vec3 camera, float partial) {
        Entity entity = level.getEntity(node.entityId());
        if (entity == null || entity.position().distanceToSqr(node.position()) > 25) return node.position().subtract(camera);
        Vec3 chest = entity.getPosition(partial).add(0, entity.getBbHeight() * 0.57, 0).subtract(camera);
        Vec3 facing = new Vec3(-chest.x, 0, -chest.z).normalize();
        double extent = Math.max(Math.abs(facing.x), Math.abs(facing.z));
        return chest.add(facing.scale(entity.getBbWidth() * 0.53 / Math.max(0.1, extent)));
    }

    private static void drawHop(VertexConsumer out, Matrix4f pose, Hop hop, Vec3 from, Vec3 to, double age) {
        Vec3 axis = to.subtract(from);
        if (axis.lengthSqr() < 0.005) return;
        Vec3 u = axis.cross(Math.abs(axis.normalize().y) > 0.92 ? new Vec3(1, 0, 0) : UP).normalize();
        Vec3 v = axis.cross(u).normalize();
        double head = Mth.clamp(age / 1.55, 0.0, 1.0);
        double first = pulse(age, 1.7, 1.05);
        double second = pulse(age, 4.35, 0.62);
        double tail = Math.exp(-Math.max(0, age - 2.0) * 0.54);
        double fade = Mth.clamp((LIFETIME - age) / 1.5, 0.0, 1.0);
        double power = (0.45 * tail + first * 0.9 + second * 0.58) * fade;
        drawShape(out, pose, hop.leader(), from, axis, u, v, head, power, 0.078 + first * 0.014);
    }

    private static double pulse(double age, double center, double width) {
        double d = (age - center) / width;
        return Math.exp(-d * d);
    }

    private static void drawShape(VertexConsumer out, Matrix4f pose, ArcShape shape, Vec3 from, Vec3 axis,
                                  Vec3 u, Vec3 v, double head, double power, double radius) {
        for (ArcShape.Stroke stroke : shape.strokes) {
            if (head <= stroke.start()) continue;
            Vec3[] local = stroke.points();
            Vec3[] path = new Vec3[local.length];
            int count = 0;
            for (int i = 0; i < local.length; i++) {
                Vec3 point = local[i];
                if (point.x > head) {
                    if (i > 0) {
                        Vec3 last = local[i - 1];
                        point = last.lerp(point, (head - last.x) / Math.max(0.0001, point.x - last.x));
                        path[count++] = from.add(axis.scale(point.x)).add(u.scale(point.y)).add(v.scale(point.z));
                    }
                    break;
                }
                path[count++] = from.add(axis.scale(point.x)).add(u.scale(point.y)).add(v.scale(point.z));
            }
            ArcRibbon.draw(out, pose, path, count, radius * stroke.width(), power * (stroke.branch() ? 0.66 : 1), stroke.branch());
        }
    }

}
