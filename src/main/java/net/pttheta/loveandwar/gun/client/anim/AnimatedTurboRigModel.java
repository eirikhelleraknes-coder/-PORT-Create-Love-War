package net.pttheta.loveandwar.gun.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.pttheta.loveandwar.Config;
import net.pttheta.loveandwar.gun.client.MuzzleFlash;
import net.pttheta.loveandwar.gun.client.geometry.TurboRigBakedModel;
import net.pttheta.loveandwar.gun.client.geometry.TurboRigModelData;
import net.pttheta.loveandwar.gun.client.geometry.TurboRigQuadBaker;
import net.pttheta.loveandwar.gun.content.GunDef;
import net.pttheta.loveandwar.gun.runtime.GunAttachments;
import net.pttheta.loveandwar.gun.runtime.GunLookup;
import net.pttheta.loveandwar.item.ModDataComponents;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;

public final class AnimatedTurboRigModel implements BakedModel {
    private final TurboRigBakedModel base;
    private final Map<String, Map<String, List<TextureAtlasSprite>>> spritesByVariantThenPart;
    private final ItemOverrides overrides;
    private static final int POSE_CACHE_CAPACITY = 32;
    private final Map<PoseCacheKey, PoseCacheEntry> poseCache = new LinkedHashMap<PoseCacheKey, PoseCacheEntry>(
        POSE_CACHE_CAPACITY, 0.75F, true
    ) {
        @Override
        protected boolean removeEldestEntry(Entry<PoseCacheKey, PoseCacheEntry> eldest) {
            return this.size() > POSE_CACHE_CAPACITY;
        }
    };
    private Matrix4f lastPosedMuzzle;

    public AnimatedTurboRigModel(TurboRigBakedModel base) {
        this.base = base;
        Map<String, Map<String, List<TextureAtlasSprite>>> byVariant = new LinkedHashMap<>();
        byVariant.put("default", extractSprites(base, "default"));
        for (String pj : base.paintjobs()) {
            byVariant.put(pj, extractSprites(base, pj));
        }
        this.spritesByVariantThenPart = Map.copyOf(byVariant);
        this.overrides = new AnimatedOverrides();
    }

    private static Map<String, List<TextureAtlasSprite>> extractSprites(TurboRigBakedModel base, String variant) {
        Map<String, List<TextureAtlasSprite>> sprites = new LinkedHashMap<>();
        for (String partName : base.partNames()) {
            sprites.put(partName, base.partQuads(partName, variant).stream().map(BakedQuad::getSprite).toList());
        }
        return Map.copyOf(sprites);
    }

    private String resolvePaintjob(ItemStack stack) {
        String raw = stack.getOrDefault(ModDataComponents.GUN_PAINTJOB, "");
        if (raw != null && !raw.isEmpty() && this.base.paintjobs().contains(raw)) {
            return raw;
        }
        return "default";
    }

    private List<BakedQuad> resolveQuads(ItemStack stack, String paintjob, boolean localPlayer, int holderId) {
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        Map<String, PartPose> poses = GunPoseResolver.currentPose(stack, partialTick, localPlayer, holderId);
        boolean hasAnim = !poses.isEmpty() && !allIdentity(poses);
        GunAttachments attachments = stack.getOrDefault(ModDataComponents.GUN_ATTACHMENTS, GunAttachments.EMPTY);
        List<String> attachmentSig = buildAttachmentSignature(attachments);
        boolean hasCustomPaint = !"default".equals(paintjob);
        boolean hasAttachments = !attachmentSig.isEmpty();

        if (!hasAnim && !hasCustomPaint && !hasAttachments) {
            return null;
        }

        Map<String, PartPose> effectivePoses = hasAnim ? poses : Map.of();
        String attachPoint = MuzzleFlash.activeAttachPoint();
        PoseCacheKey key = new PoseCacheKey(holderId, attachPoint, paintjob, attachmentSig, effectivePoses);
        PoseCacheEntry cached = this.poseCache.get(key);
        if (cached != null) {
            this.lastPosedMuzzle = cached.muzzle();
            return cached.quads();
        }

        Function<String, Matrix4f> nodePoseFn = nodeName -> {
            PartPose nodePose = effectivePoses.get(nodeName);
            return nodePose != null && !nodePose.isIdentity() ? nodePose.toMatrix() : null;
        };

        TurboRigModelData data = this.base.rawData();
        this.lastPosedMuzzle = resolvePosedMuzzle(attachPoint, attachments, nodePoseFn);
        Map<String, Matrix4f> posed = hasAnim ? this.base.posedPartTransforms(nodePoseFn) : Map.of();
        Set<String> hiddenParts = resolveHiddenDefaultParts(stack, attachments);
        Map<String, List<TextureAtlasSprite>> variantSprites = this.spritesByVariantThenPart.getOrDefault(
            paintjob,
            this.spritesByVariantThenPart.get("default")
        );

        List<BakedQuad> out = new ArrayList<>();
        UnaryOperator<Vector3f> root = this.base.rootTransform();

        for (TurboRigModelData.PartDef part : data.parts().values()) {
            if (hiddenParts.contains(part.name())) {
                continue;
            }
            Matrix4f basePartMtx = this.base.partTransform(part.name());
            Matrix4f placement = hasAnim ? posed.getOrDefault(part.name(), basePartMtx) : basePartMtx;

            if (!hasAnim || placement.equals(basePartMtx, 1.0E-6F)) {
                out.addAll(this.base.partQuads(part.name(), paintjob));
            } else {
                List<TextureAtlasSprite> sprites = variantSprites.getOrDefault(part.name(), List.of());
                out.addAll(bakePartWithTransform(part, sprites, placement, root, this.base.partQuads(part.name(), paintjob)));
            }
        }

        if (hasAttachments) {
            appendAttachmentQuads(out, attachments.scope(), "sights", "eye_line", nodePoseFn, root);
            appendAttachmentQuads(out, attachments.barrel(), "barrel", null, nodePoseFn, root);
            appendAttachmentQuads(out, attachments.grip(), "grip", null, nodePoseFn, root);
            appendAttachmentQuads(out, attachments.stock(), "stock", null, nodePoseFn, root);
            appendAttachmentQuads(out, attachments.generic(), "generic", null, nodePoseFn, root);
        }

        List<BakedQuad> result = List.copyOf(out);
        this.poseCache.put(key, new PoseCacheEntry(result, this.lastPosedMuzzle));
        return result;
    }

    private Matrix4f resolvePosedMuzzle(String attachPoint, GunAttachments attachments, Function<String, Matrix4f> nodePoseFn) {
        if ("shoot_origin".equals(attachPoint) && !attachments.barrel().isEmpty()) {
            TurboRigBakedModel barrelRig = TurboRigBakedModel.unwrapRig(attachments.barrel().get(0));
            Matrix4f barrelMount = this.base.attachPointMatrix("barrel", nodePoseFn);
            if (barrelRig != null && barrelMount != null) {
                Matrix4f barrelShoot = barrelRig.attachPointMatrix("shoot_origin");
                if (barrelShoot != null) {
                    return new Matrix4f(barrelMount).mul(barrelShoot);
                }
            }
        }
        return this.base.attachPointMatrix(attachPoint, nodePoseFn);
    }

    private void appendAttachmentQuads(
        List<BakedQuad> out,
        List<ItemStack> stacks,
        String primaryMountPoint,
        String fallbackMountPoint,
        Function<String, Matrix4f> nodePoseFn,
        UnaryOperator<Vector3f> root
    ) {
        if (stacks.isEmpty()) {
            return;
        }
        Matrix4f mount = this.base.attachPointMatrix(primaryMountPoint, nodePoseFn);
        if (mount == null && fallbackMountPoint != null) {
            mount = this.base.attachPointMatrix(fallbackMountPoint, nodePoseFn);
        }
        if (mount == null) {
            return;
        }
        for (ItemStack attStack : stacks) {
            TurboRigBakedModel attRig = TurboRigBakedModel.unwrapRig(attStack);
            if (attRig == null) {
                continue;
            }
            for (TurboRigModelData.PartDef attPart : attRig.rawData().parts().values()) {
                List<BakedQuad> defaultQuads = attRig.partQuads(attPart.name());
                List<TextureAtlasSprite> sprites = defaultQuads.stream().map(BakedQuad::getSprite).toList();
                Matrix4f attPlacement = new Matrix4f(mount).mul(attRig.partTransform(attPart.name()));
                out.addAll(bakePartWithTransform(attPart, sprites, attPlacement, root, List.of()));
            }
        }
    }

    private static List<BakedQuad> bakePartWithTransform(
        TurboRigModelData.PartDef part,
        List<TextureAtlasSprite> sprites,
        Matrix4f placement,
        UnaryOperator<Vector3f> root,
        List<BakedQuad> fallback
    ) {
        int expectedFaces = 0;
        for (TurboRigModelData.TurboElement element : part.elements()) {
            expectedFaces += element.faces().size();
        }
        if (sprites.size() != expectedFaces) {
            return fallback;
        }
        int[] cursor = new int[]{0};
        Function<String, TextureAtlasSprite> spriteByFaceOrder = ignored -> cursor[0] < sprites.size() ? sprites.get(cursor[0]++) : null;
        UnaryOperator<Vector3f> postTransform = v -> root.apply(placement.transformPosition(new Vector3f(v)));
        List<BakedQuad> partQuads = new ArrayList<>(expectedFaces);
        for (TurboRigModelData.TurboElement element : part.elements()) {
            partQuads.addAll(TurboRigQuadBaker.bakeElement(element, spriteByFaceOrder, postTransform));
        }
        return TurboRigQuadBaker.applyMaterial(partQuads, part.material());
    }

    private static Set<String> resolveHiddenDefaultParts(ItemStack stack, GunAttachments attachments) {
        if (attachments.equals(GunAttachments.EMPTY)) {
            return Set.of();
        }
        Optional<GunDef> defOpt = GunLookup.gunDef(stack);
        if (defOpt.isEmpty()) {
            return Set.of();
        }
        GunDef.AttachmentSlots slots = defOpt.get().attachmentSlots();
        Set<String> hidden = new HashSet<>();
        if (!attachments.scope().isEmpty() && slots.scope().hideDefaultMesh()) {
            hidden.add("sights");
        }
        if (!attachments.barrel().isEmpty() && slots.barrel().hideDefaultMesh()) {
            hidden.add("barrel");
        }
        if (!attachments.grip().isEmpty() && slots.grip().hideDefaultMesh()) {
            hidden.add("grip");
        }
        if (!attachments.stock().isEmpty() && slots.stock().hideDefaultMesh()) {
            hidden.add("stock");
        }
        return hidden;
    }

    private static List<String> buildAttachmentSignature(GunAttachments attachments) {
        if (attachments.equals(GunAttachments.EMPTY)) {
            return List.of();
        }
        List<String> sig = new ArrayList<>();
        appendCatSig(sig, "s", attachments.scope());
        appendCatSig(sig, "b", attachments.barrel());
        appendCatSig(sig, "g", attachments.grip());
        appendCatSig(sig, "t", attachments.stock());
        appendCatSig(sig, "x", attachments.generic());
        return sig.isEmpty() ? List.of() : List.copyOf(sig);
    }

    private static void appendCatSig(List<String> sig, String prefix, List<ItemStack> list) {
        for (ItemStack s : list) {
            if (!s.isEmpty()) {
                sig.add(prefix + ":" + GunLookup.contentKey(s));
            }
        }
    }

    private static boolean allIdentity(Map<String, PartPose> poses) {
        for (PartPose pose : poses.values()) {
            if (!pose.isIdentity()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction face, RandomSource random) {
        return this.base.getQuads(state, face, random);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return this.base.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return this.base.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return this.base.usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {
        return this.base.isCustomRenderer();
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return this.base.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return this.base.getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {
        return this.overrides;
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext transformType, PoseStack poseStack, boolean applyLeftHandTransform) {
        if (this.base.drawsAsIcon()) {
            return this.base.applyTransform(transformType, poseStack, applyLeftHandTransform);
        } else {
            BakedModel icon = this.base.flatIconModel();
            if (transformType == ItemDisplayContext.GUI && icon != null) {
                return icon;
            } else {
                if (Config.GUN_DIAGNOSTICS != null && Config.GUN_DIAGNOSTICS.get()) {
                    LoggerFactory.getLogger("createloveandwar/ctx").info("CTX outer={} left={}", transformType, applyLeftHandTransform);
                }

                TurboRigBakedModel.ADS_EYE_LINE_FOR_FRAME.set(TurboRigBakedModel.adsEyeLine(this.base, transformType));
                TurboRigBakedModel.CONTEXT_FOR_FRAME.set(transformType);

                try {
                    TurboRigBakedModel.applyRigTransform(this.getTransforms(), transformType, applyLeftHandTransform, poseStack);
                    TurboRigBakedModel.captureMuzzleFor(this.base, transformType, poseStack);
                } finally {
                    TurboRigBakedModel.ADS_EYE_LINE_FOR_FRAME.remove();
                }

                return this;
            }
        }
    }

    public TurboRigBakedModel baseRig() {
        return this.base;
    }

    private final class AnimatedOverrides extends ItemOverrides {
        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
            LocalPlayer me = Minecraft.getInstance().player;
            boolean localPlayer = me != null && entity == me && ItemStack.isSameItem(stack, me.getMainHandItem());
            ItemStack effectiveStack = localPlayer ? me.getMainHandItem() : stack;
            int holderId = !localPlayer && entity != null && entity != me ? entity.getId() : -1;
            String paintjob = AnimatedTurboRigModel.this.resolvePaintjob(effectiveStack);
            List<BakedQuad> quads = AnimatedTurboRigModel.this.resolveQuads(effectiveStack, paintjob, localPlayer, holderId);
            if (quads == null && "default".equals(paintjob)) {
                return AnimatedTurboRigModel.this;
            }
            List<BakedQuad> finalQuads = quads != null ? quads : AnimatedTurboRigModel.this.base.getQuads(null, null, null);
            return new PosedModel(finalQuads, AnimatedTurboRigModel.this.lastPosedMuzzle, paintjob);
        }
    }

    private record PoseCacheEntry(List<BakedQuad> quads, Matrix4f muzzle) {
    }

    private record PoseCacheKey(int holderId, String attachPoint, String paintjob, List<String> attachments, Map<String, PartPose> poses) {
    }

    private final class PosedModel implements BakedModel {
        private final List<BakedQuad> quads;
        private final Matrix4f posedMuzzle;
        private final String paintjob;

        PosedModel(List<BakedQuad> quads, Matrix4f posedMuzzle, String paintjob) {
            this.quads = quads;
            this.posedMuzzle = posedMuzzle;
            this.paintjob = paintjob;
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction face, RandomSource random) {
            if (face != null) {
                return List.of();
            } else {
                if (MuzzleFlash.active() && TurboRigBakedModel.CONTEXT_FOR_FRAME.get() != null && TurboRigBakedModel.CONTEXT_FOR_FRAME.get().firstPerson()) {
                    List<BakedQuad> flash = MuzzleFlash.quadsFor(AnimatedTurboRigModel.this.base, this.posedMuzzle);
                    if (!flash.isEmpty()) {
                        List<BakedQuad> combined = new ArrayList<>(this.quads.size() + flash.size());
                        combined.addAll(this.quads);
                        combined.addAll(flash);
                        return combined;
                    }
                }

                return this.quads;
            }
        }

        @Override
        public boolean useAmbientOcclusion() {
            return AnimatedTurboRigModel.this.base.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return AnimatedTurboRigModel.this.base.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return AnimatedTurboRigModel.this.base.usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return AnimatedTurboRigModel.this.base.getParticleIcon();
        }

        @Override
        public ItemTransforms getTransforms() {
            return AnimatedTurboRigModel.this.base.getTransforms();
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext transformType, PoseStack poseStack, boolean applyLeftHandTransform) {
            BakedModel icon = AnimatedTurboRigModel.this.base.flatIconModel(this.paintjob);
            if (transformType == ItemDisplayContext.GUI && icon != null) {
                return icon;
            } else {
                if (Config.GUN_DIAGNOSTICS != null && Config.GUN_DIAGNOSTICS.get()) {
                    LoggerFactory.getLogger("createloveandwar/ctx")
                        .info(
                            "CTX posed={} left={} scale={}",
                            transformType,
                            applyLeftHandTransform,
                            this.getTransforms().getTransform(transformType).scale
                        );
                }

                TurboRigBakedModel.ADS_EYE_LINE_FOR_FRAME.set(TurboRigBakedModel.adsEyeLine(AnimatedTurboRigModel.this.base, transformType));
                TurboRigBakedModel.CONTEXT_FOR_FRAME.set(transformType);

                try {
                    TurboRigBakedModel.applyRigTransform(this.getTransforms(), transformType, applyLeftHandTransform, poseStack);
                    TurboRigBakedModel.captureMuzzleFor(AnimatedTurboRigModel.this.base, transformType, poseStack);
                } finally {
                    TurboRigBakedModel.ADS_EYE_LINE_FOR_FRAME.remove();
                }

                return this;
            }
        }
    }
}
