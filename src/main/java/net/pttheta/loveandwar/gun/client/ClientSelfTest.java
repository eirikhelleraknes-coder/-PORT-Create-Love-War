package net.pttheta.loveandwar.gun.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent.Post;
import net.pttheta.loveandwar.gun.content.ActionDef;
import net.pttheta.loveandwar.gun.content.ActionGroup;
import net.pttheta.loveandwar.gun.content.GunDef;
import net.pttheta.loveandwar.gun.runtime.GunLookup;
import net.pttheta.loveandwar.gun.runtime.RecoilModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
    modid = "createloveandwar",
    value = {Dist.CLIENT}
)
public final class ClientSelfTest {
    private static final boolean ENABLED = Boolean.getBoolean("lw.selftest.client");
    private static final int FRAMES = 30;
    private static final int MAX_SHOTS = 8;
    private static final List<int[]> PENDING = new ArrayList<>();
    private static int shots;
    private static final boolean RECOIL = Boolean.getBoolean("lw.selftest.recoil");
    private static final Logger LOGGER = LoggerFactory.getLogger("createloveandwar/recoiltest");
    private static final Object[][] RECOIL_RUNS = new Object[][]{
        {"wf54", 1, 0, 0.0},
        {"wf54", 10, 2, 0.0},
        {"wf54", 10, 2, 0.3},
        {"mat49", 1, 0, 0.0},
        {"mat49", 12, 2, 0.0},
        {"mars", 1, 0, 0.0},
        {"walker", 1, 0, 0.0},
        {"martini_henry", 1, 0, 0.0},
        {"caws", 1, 0, 0.0},
        {"tankgewehr", 1, 0, 0.0},
        {"gepard_m3", 1, 0, 0.0}
    };
    private static int recoilRun = -1;
    private static int recoilTick;
    private static int recoilWait;
    private static final boolean FLASH = Boolean.getBoolean("lw.selftest.flash");
    private static final String[] FLASH_GUNS = System.getProperty("lw.selftest.flash.guns", "").split(",");
    private static int flashGun = -1;
    private static long flashT0;
    private static int flashStage;
    private static int[] flashBaseline;
    private static int flashFrames;
    private static double flashMax;
    private static final StringBuilder FLASH_LINE = new StringBuilder();
    private static final boolean FPS = Boolean.getBoolean("lw.selftest.fps");
    private static long fpsStart;
    private static long fpsLast;
    private static long fpsFrames;
    private static long fpsWorst;
    private static long fpsPrev;
    private static final List<Double> FPS_FRAME_MS = new ArrayList<>();

    private ClientSelfTest() {
    }

    public static void onFirstSegment() {
        if (ENABLED && shots < 8 && PENDING.isEmpty()) {
            shots++;

            for (int i = 0; i < 30; i++) {
                PENDING.add(new int[]{i + 1, shots, i});
            }
        }
    }

    @SubscribeEvent
    static void onFrame(Post event) {
        if (ENABLED && !PENDING.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();

            for (int[] p : new ArrayList<>(PENDING)) {
                if (--p[0] <= 0) {
                    PENDING.remove(p);
                    Screenshot.grab(mc.gameDirectory, "lw_shot" + p[1] + "_t" + p[2] + ".png", mc.getMainRenderTarget(), c -> {
                    });
                }
            }
        }
    }

    @SubscribeEvent
    static void onRecoilTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (RECOIL && mc.player != null && recoilRun < RECOIL_RUNS.length) {
            if (recoilRun < 0) {
                if (++recoilWait < 120) {
                    return;
                }

                recoilRun = 0;
                recoilTick = -1;
            }

            Object[] run = RECOIL_RUNS[recoilRun];
            String gun = (String)run[0];
            int shots = (Integer)run[1];
            int gap = (Integer)run[2];
            double pull = (Double)run[3];
            if (recoilTick == -1) {
                mc.player.setXRot(0.0F);
                recoilTick = -2;
            } else {
                if (recoilTick == -2) {
                    LOGGER.info(
                        "RECOIL start gun={} shots={} gap={} pull={} peak={} deg (impulse {} Ns, free recoil {} m/s)",
                        new Object[]{
                            gun,
                            shots,
                            gap,
                            pull,
                            String.format("%.2f", RecoilModel.peakDegrees(gun)),
                            String.format("%.1f", RecoilModel.impulse(gun)),
                            String.format("%.2f", RecoilModel.freeRecoilVelocity(gun))
                        }
                    );
                    recoilTick = 0;
                }

                if (shots > 0 && gap >= 0 && recoilTick < shots * Math.max(1, gap == 0 ? 1 : gap) && (gap == 0 ? recoilTick == 0 : recoilTick % gap == 0)) {
                    CameraRecoil.testKick(gun);
                }

                if (pull > 0.0 && recoilTick >= shots * Math.max(1, gap) && -mc.player.getXRot() > 0.0F) {
                    mc.player.setXRot((float)Math.min(0.0, (double)mc.player.getXRot() + pull));
                }

                LOGGER.info("RECOIL gun={} t={} up={}", new Object[]{gun, recoilTick, String.format("%.3f", -mc.player.getXRot())});
                if (++recoilTick >= 70) {
                    recoilRun++;
                    recoilTick = -1;
                }
            }
        }
    }

    private static int[] sampleFrame(Minecraft mc) {
        NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());

        int[] var11;
        try {
            int w = img.getWidth();
            int h = img.getHeight();
            int[] out = new int[(w + 5) / 6 * ((h + 5) / 6)];
            int i = 0;

            for (int y = 0; y < h; y += 6) {
                for (int x = 0; x < w; x += 6) {
                    int c = img.getPixelRGBA(x, y);
                    out[i++] = c & 16777215;
                }
            }

            var11 = out;
        } catch (Throwable var10) {
            if (img != null) {
                try {
                    img.close();
                } catch (Throwable var9) {
                    var10.addSuppressed(var9);
                }
            }

            throw var10;
        }

        if (img != null) {
            img.close();
        }

        return var11;
    }

    @SubscribeEvent
    static void onFlashFrame(Post event) {
        if (FLASH && FLASH_GUNS.length != 0 && !FLASH_GUNS[0].isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.screen == null) {
                long now = System.nanoTime();
                if (flashGun < 0) {
                    flashGun = 0;
                    flashStage = 0;
                    flashT0 = now + 4000000000L;
                }

                if (flashGun >= FLASH_GUNS.length) {
                    if (flashGun == FLASH_GUNS.length) {
                        LOGGER.info("FLASHTEST done");
                        flashGun++;
                    }
                } else if (now >= flashT0) {
                    String gun = FLASH_GUNS[flashGun];
                    switch (flashStage) {
                        case 0:
                            mc.player.connection.sendCommand("item replace entity @s weapon.mainhand with createloveandwar:" + gun);
                            flashStage = 1;
                            flashT0 = now + 1500000000L;
                            break;
                        case 1:
                            flashBaseline = sampleFrame(mc);
                            ItemStack stack = mc.player.getMainHandItem();
                            String key = null;
                            Optional<GunDef> def = GunLookup.gunDef(stack);
                            if (def.isPresent()) {
                                for (ActionGroup g : def.get().actionGroups()) {
                                    for (ActionDef a : g.actions()) {
                                        if (key == null && "AttachEffect".equals(a.actionType())) {
                                            key = g.key();
                                        }
                                    }
                                }
                            }

                            if (key == null) {
                                LOGGER.info("FLASHTEST gun={} no flash group (held: {})", gun, stack.getItem());
                                flashGun++;
                                flashStage = 0;
                                flashT0 = now + 200000000L;
                                return;
                            }

                            MuzzleFlash.onPredicted(stack, key);
                            flashFrames = 0;
                            flashMax = 0.0;
                            FLASH_LINE.setLength(0);
                            flashStage = 2;
                            flashT0 = now;
                            break;
                        case 2:
                            if (!MuzzleFlash.active()) {
                                if (flashFrames > 0 || now > flashT0 + 400000000L) {
                                    LOGGER.info(
                                        "FLASHTEST gun={} max screen fraction brighter={} frames: {}",
                                        new Object[]{gun, String.format("%.3f", flashMax), FLASH_LINE.toString().trim()}
                                    );
                                    flashGun++;
                                    flashStage = 0;
                                    flashT0 = now + 500000000L;
                                }

                                return;
                            }

                            int[] cur = sampleFrame(mc);
                            int diff = 0;

                            for (int i = 0; i < cur.length && i < flashBaseline.length; i++) {
                                int ax = cur[i];
                                int b = flashBaseline[i];
                                int d = Math.abs((ax & 0xFF) - (b & 0xFF))
                                    + Math.abs((ax >> 8 & 0xFF) - (b >> 8 & 0xFF))
                                    + Math.abs((ax >> 16 & 0xFF) - (b >> 16 & 0xFF));
                                if (d > 90) {
                                    diff++;
                                }
                            }

                            double frac = (double)diff / (double)cur.length;
                            flashMax = Math.max(flashMax, frac);
                            FLASH_LINE.append(String.format("%.3f ", frac));
                            flashFrames++;
                    }
                }
            }
        }
    }

    @SubscribeEvent
    static void onFpsFrame(Post event) {
        if (FPS) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                long now = System.nanoTime();
                if (fpsStart == 0L) {
                    fpsStart = now + 15000000000L;
                }

                if (now >= fpsStart) {
                    if (fpsPrev != 0L) {
                        FPS_FRAME_MS.add((double)(now - fpsPrev) / 1000000.0);
                    }

                    fpsPrev = now;
                    if (now - fpsStart > 40000000000L && fpsLast == 0L) {
                        fpsLast = now;
                        List<Double> sorted = new ArrayList<>(FPS_FRAME_MS);
                        Collections.sort(sorted);
                        double total = 0.0;

                        for (double d : sorted) {
                            total += d;
                        }

                        double avgMs = total / (double)sorted.size();
                        double p99 = sorted.get((int)((double)sorted.size() * 0.99));
                        LOGGER.info(
                            "FPSTEST frames={} avg fps={} avg frame={} ms, 99th percentile frame={} ms (1% low {} fps), worst {} ms",
                            new Object[]{
                                sorted.size(),
                                String.format("%.1f", 1000.0 / avgMs),
                                String.format("%.2f", avgMs),
                                String.format("%.2f", p99),
                                String.format("%.1f", 1000.0 / p99),
                                String.format("%.1f", sorted.get(sorted.size() - 1))
                            }
                        );
                    }
                }
            }
        }
    }
}
