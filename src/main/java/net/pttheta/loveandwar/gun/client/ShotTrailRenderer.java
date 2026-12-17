package net.pttheta.loveandwar.gun.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.pttheta.loveandwar.Config;
import net.pttheta.loveandwar.gun.client.geometry.TurboRigBakedModel;
import net.pttheta.loveandwar.gun.content.ActionGroup;
import net.pttheta.loveandwar.gun.content.GunDef;
import net.pttheta.loveandwar.gun.content.stat.ModifierSource;
import net.pttheta.loveandwar.gun.content.stat.StatResolver;
import net.pttheta.loveandwar.gun.network.SBulletSegment;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
    modid = "createloveandwar",
    value = {Dist.CLIENT}
)
public final class ShotTrailRenderer {
    private static final float WIDTH = 0.05F;
    private static final float LENGTH = 10.0F;
    private static final double SPEED = 10.0;
    private static final float R = 1.0F;
    private static final float G = 1.0F;
    private static final float B = 0.5F;
    private static final float A = 1.0F;
    private static final List<ShotTrailRenderer.Trail> TRAILS = new ArrayList<>();
    private static final Map<Integer, ShotTrailRenderer.Flight> FLIGHTS = new HashMap<>();
    private static final double BLEND_BLOCKS = 15.0;
    private static final Logger LOGGER = LoggerFactory.getLogger("createloveandwar/tracer");
    private static final double PARTICLE_SPEED_SCALE = 0.06;

    private ShotTrailRenderer() {
    }

    public static void add(Vec3 origin, Vec3 end) {
        synchronized (TRAILS) {
            if (TRAILS.size() < 256) {
                ShotTrailRenderer.Trail trail = new ShotTrailRenderer.Trail(origin, end);
                TRAILS.add(trail);
                if (Config.GUN_DIAGNOSTICS != null && (Boolean)Config.GUN_DIAGNOSTICS.get()) {
                    LOGGER.info(
                        "TRACER add origin={} end={} dist={} lifetime={}t",
                        new Object[]{origin, end, String.format("%.1f", origin.distanceTo(end)), trail.lifetime}
                    );
                }
            }
        }
    }

    public static void segment(SBulletSegment s, Vec3 muzzleOffset) {
        synchronized (TRAILS) {
            ShotTrailRenderer.Flight flight = FLIGHTS.get(s.bulletId());
            if (flight == null) {
                if (FLIGHTS.size() >= 512) {
                    return;
                }

                flight = new ShotTrailRenderer.Flight(muzzleOffset);
                FLIGHTS.put(s.bulletId(), flight);
            }

            flight.next(s.from(), s.to(), s.last());
        }
    }

    @SubscribeEvent
    static void onClientTick(Post event) {
        synchronized (TRAILS) {
            TRAILS.removeIf(ShotTrailRenderer.Trail::tickAndCheckFinished);
            FLIGHTS.values().removeIf(ShotTrailRenderer.Flight::tickAndCheckFinished);
        }
    }

    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == Stage.AFTER_PARTICLES) {
            List<ShotTrailRenderer.Trail> snapshot;
            List<ShotTrailRenderer.Flight> flights;
            synchronized (TRAILS) {
                if (TRAILS.isEmpty() && FLIGHTS.isEmpty()) {
                    return;
                }

                snapshot = List.copyOf(TRAILS);
                flights = List.copyOf(FLIGHTS.values());
            }

            Camera camera = event.getCamera();
            Vec3 cameraPos = camera.getPosition();
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            PoseStack poseStack = event.getPoseStack();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.depthMask(false);

            for (ShotTrailRenderer.Trail trail : snapshot) {
                trail.render(poseStack, cameraPos, partial);
            }

            for (ShotTrailRenderer.Flight flight : flights) {
                flight.render(poseStack, cameraPos, partial);
            }

            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }

    public static void muzzleParticles(Vec3 origin, Vec3 direction, int count) {
        muzzleParticles(origin, direction, count, null);
    }

    public static void muzzleParticles(Vec3 origin, Vec3 direction, int count, GunDef def) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            double scale = Config.MUZZLE_SMOKE == null ? 1.0 : (Double)Config.MUZZLE_SMOKE.get();
            if (!(scale <= 0.0)) {
                Vec3 look = direction.lengthSqr() < 1.0E-8 ? new Vec3(0.0, 0.0, 1.0) : direction.normalize();
                ShotTrailRenderer.AuthoredEffect authored = def == null ? null : authoredEffect(def);
                if (authored != null) {
                    spawnAuthored(mc, origin, look, authored, scale);
                } else if (count > 0) {
                    mc.level
                        .addParticle(
                            ParticleTypes.SMOKE,
                            origin.x + look.x * 0.1,
                            origin.y + look.y * 0.1,
                            origin.z + look.z * 0.1,
                            look.x * 0.03 + jitter(1) * 0.2,
                            look.y * 0.03 + jitter(1) * 0.2,
                            look.z * 0.03 + jitter(1) * 0.2
                        );
                }
            }
        }
    }

    private static ShotTrailRenderer.AuthoredEffect authoredEffect(GunDef def) {
        ActionGroup group = def.actionGroups()
            .stream()
            .filter(g -> g.actions().stream().anyMatch(a -> "Shoot".equals(a.actionType()) || "SpawnParticle".equals(a.actionType())))
            .findFirst()
            .orElse(null);
        if (group == null) {
            return null;
        } else {
            List<ModifierSource> sources = List.of(ModifierSource.of("group", group.modifiers()));
            String typeId = StatResolver.resolveOverride("particle_type", "", sources);
            int count = Math.round(StatResolver.resolve("particle_count", 0.0F, sources));
            if (!typeId.isEmpty() && count > 0) {
                ResourceLocation id = ResourceLocation.tryParse(typeId);
                if (id == null) {
                    return null;
                } else {
                    ParticleType<?> type = (ParticleType<?>)BuiltInRegistries.PARTICLE_TYPE.get(id);
                    return type instanceof SimpleParticleType simple
                        ? new ShotTrailRenderer.AuthoredEffect(
                            simple,
                            count,
                            (double)StatResolver.resolve("particle_spread", 0.0F, sources),
                            (double)StatResolver.resolve("particle_speed", 0.0F, sources),
                            (double)StatResolver.resolve("particle_dispersion", 0.0F, sources),
                            (double)StatResolver.resolve("particle_scale", 0.0F, sources),
                            Math.round(StatResolver.resolve("particle_lifetime", 0.0F, sources))
                        )
                        : null;
                }
            } else {
                return null;
            }
        }
    }

    private static void spawnAuthored(Minecraft mc, Vec3 origin, Vec3 look, ShotTrailRenderer.AuthoredEffect fx, double scale) {
        int spawned = Math.min(120, (int)Math.ceil((double)fx.count() * scale));
        Vec3 up = Math.abs(look.y) > 0.99 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        Vec3 right = look.cross(up).normalize();
        Vec3 realUp = right.cross(look).normalize();
        double maxAngle = Math.toRadians(fx.spreadDegrees());

        for (int i = 0; i < spawned; i++) {
            double theta = Math.random() * Math.PI * 2.0;
            double r = Math.sqrt(Math.random()) * maxAngle;
            Vec3 dir = look.scale(Math.cos(r)).add(right.scale(Math.sin(r) * Math.cos(theta))).add(realUp.scale(Math.sin(r) * Math.sin(theta))).normalize();
            double along = Math.random() * fx.dispersion();
            Vec3 at = origin.add(look.scale(0.1)).add(dir.scale(along));
            double speed = fx.speed() * 0.06 * (0.4 + Math.random() * 0.6);
            if (fx.scale() <= 0.0 && fx.lifetimeTicks() <= 0) {
                mc.level.addParticle(fx.type(), at.x, at.y, at.z, dir.x * speed, dir.y * speed, dir.z * speed);
            } else {
                Particle particle = mc.particleEngine.createParticle(fx.type(), at.x, at.y, at.z, dir.x * speed, dir.y * speed, dir.z * speed);
                if (particle != null) {
                    if (fx.scale() > 0.0) {
                        particle.scale((float)fx.scale());
                    }

                    if (fx.lifetimeTicks() > 0) {
                        particle.setLifetime((int)Math.max(1.0, (double)fx.lifetimeTicks() * (0.6 + Math.random() * 0.8)));
                    }
                }
            }
        }
    }

    private static double jitter(int strength) {
        return (Math.random() * 0.6 - 0.3) * (double)strength / 20.0;
    }

    public static Vec3 localMuzzle(Vec3 fallback) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            float hip = 1.0F - AdsBlendState.blend();
            Vec3 look = mc.player.getLookAngle();
            Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
            return mc.player.getEyePosition().add(look.scale(forwardToMuzzle())).add(right.scale(0.18 * (double)hip)).subtract(0.0, 0.12 * (double)hip, 0.0);
        } else {
            return fallback;
        }
    }

    private static double forwardToMuzzle() {
        double captured = TurboRigBakedModel.muzzleForwardDistance();
        return captured > 0.2 ? captured : 1.1;
    }

    public static Vec3 muzzleFor(LivingEntity shooter, Vec3 fallback) {
        Minecraft mc = Minecraft.getInstance();
        if (shooter == null) {
            return fallback;
        } else if (mc.player == shooter && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            return localMuzzle(fallback);
        } else {
            double barrel = Math.max(0.6, Math.min(2.0, forwardToMuzzle()));
            Vec3 look = shooter.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0.0, look.z);
            Vec3 right = flat.lengthSqr() < 1.0E-8 ? new Vec3(1.0, 0.0, 0.0) : flat.normalize().cross(new Vec3(0.0, 1.0, 0.0)).normalize().scale(-1.0);
            return shooter.getEyePosition().add(look.scale(barrel)).add(right.scale(0.28)).subtract(0.0, 0.25, 0.0);
        }
    }

    private static record AuthoredEffect(
        ParticleOptions type, int count, double spreadDegrees, double speed, double dispersion, double scale, int lifetimeTicks
    ) {
    }

    private static final class Flight {
        private final Vec3 muzzleOffset;
        private Vec3 from;
        private Vec3 to;
        private Vec3 direction = new Vec3(0.0, 0.0, 1.0);
        private double travelledBefore;
        private int ticksSinceSegment;
        private boolean last;

        Flight(Vec3 muzzleOffset) {
            this.muzzleOffset = muzzleOffset;
        }

        void next(Vec3 segmentFrom, Vec3 segmentTo, boolean isLast) {
            if (this.to != null) {
                this.travelledBefore = this.travelledBefore + this.to.subtract(this.from).length();
            }

            this.from = segmentFrom;
            this.to = segmentTo;
            Vec3 delta = segmentTo.subtract(segmentFrom);
            if (delta.lengthSqr() > 1.0E-8) {
                this.direction = delta.normalize();
            }

            this.ticksSinceSegment = 0;
            this.last = isLast;
        }

        boolean tickAndCheckFinished() {
            this.ticksSinceSegment++;
            return this.last ? this.ticksSinceSegment >= 2 : this.ticksSinceSegment >= 6;
        }

        void render(PoseStack poseStack, Vec3 cameraPos, float partial) {
            if (this.from != null) {
                double along = Math.min(1.0, (double)((float)this.ticksSinceSegment + partial));
                Vec3 head = this.from.add(this.to.subtract(this.from).scale(along));
                double travelled = this.travelledBefore + this.to.subtract(this.from).length() * along;
                double ahead = this.muzzleOffset.dot(this.direction);
                head = head.add(this.muzzleOffset.subtract(this.direction.scale(ahead)))
                    .add(this.direction.scale(ahead * Math.max(0.0, 1.0 - travelled / 15.0)));
                double length = Math.min(10.0, travelled);
                if (!(length < 0.05)) {
                    Vec3 center = head.subtract(this.direction.scale(length * 0.5));
                    Vec3 toCamera = center.subtract(cameraPos);
                    if (!(toCamera.lengthSqr() < 1.0E-8)) {
                        Vec3 yAxis = this.direction.cross(toCamera.normalize());
                        if (!(yAxis.lengthSqr() < 1.0E-8)) {
                            yAxis = yAxis.normalize().scale(0.025F);
                            Vec3 xAxis = this.direction.scale(length * 0.5);
                            poseStack.pushPose();
                            poseStack.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
                            Matrix4f matrix = poseStack.last().pose();
                            BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                            ShotTrailRenderer.Trail.vertex(buffer, matrix, yAxis.add(xAxis));
                            ShotTrailRenderer.Trail.vertex(buffer, matrix, yAxis.subtract(xAxis));
                            ShotTrailRenderer.Trail.vertex(buffer, matrix, yAxis.scale(-1.0).subtract(xAxis));
                            ShotTrailRenderer.Trail.vertex(buffer, matrix, yAxis.scale(-1.0).add(xAxis));
                            BufferUploader.drawWithShader(buffer.buildOrThrow());
                            poseStack.popPose();
                        }
                    }
                }
            }
        }
    }

    private static final class Trail {
        private final Vec3 origin;
        private final Vec3 direction;
        private final int lifetime;
        private int ticks;

        Trail(Vec3 origin, Vec3 end) {
            this.origin = origin;
            Vec3 delta = end.subtract(origin);
            this.direction = delta.lengthSqr() < 1.0E-8 ? new Vec3(0.0, 0.0, 1.0) : delta.normalize();
            this.lifetime = Math.max(1, Mth.floor((delta.length() - 10.0) / 10.0));
        }

        boolean tickAndCheckFinished() {
            return ++this.ticks >= this.lifetime;
        }

        void render(PoseStack poseStack, Vec3 cameraPos, float partial) {
            double centerT = 5.0 + (double)((float)this.ticks + partial) * 10.0;
            Vec3 center = this.origin.add(this.direction.scale(centerT));
            Vec3 toCamera = center.subtract(cameraPos);
            if (!(toCamera.lengthSqr() < 1.0E-8)) {
                Vec3 yAxis = this.direction.cross(toCamera.normalize());
                if (!(yAxis.lengthSqr() < 1.0E-8)) {
                    yAxis = yAxis.normalize().scale(0.025F);
                    Vec3 xAxis = this.direction.scale(5.0);
                    poseStack.pushPose();
                    poseStack.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
                    Matrix4f matrix = poseStack.last().pose();
                    BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                    vertex(buffer, matrix, yAxis.add(xAxis));
                    vertex(buffer, matrix, yAxis.subtract(xAxis));
                    vertex(buffer, matrix, yAxis.scale(-1.0).subtract(xAxis));
                    vertex(buffer, matrix, yAxis.scale(-1.0).add(xAxis));
                    BufferUploader.drawWithShader(buffer.buildOrThrow());
                    poseStack.popPose();
                }
            }
        }

        private static void vertex(BufferBuilder buffer, Matrix4f matrix, Vec3 v) {
            buffer.addVertex(matrix, (float)v.x, (float)v.y, (float)v.z).setColor(1.0F, 1.0F, 0.5F, 1.0F);
        }
    }
}
