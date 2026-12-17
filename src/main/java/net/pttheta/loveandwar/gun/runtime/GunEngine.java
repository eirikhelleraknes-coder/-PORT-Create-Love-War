package net.pttheta.loveandwar.gun.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.pttheta.loveandwar.Config;
import net.pttheta.loveandwar.gun.content.ActionDef;
import net.pttheta.loveandwar.gun.content.ActionGroup;
import net.pttheta.loveandwar.gun.content.AttachmentDef;
import net.pttheta.loveandwar.gun.content.GunDef;
import net.pttheta.loveandwar.gun.content.InputHandler;
import net.pttheta.loveandwar.gun.content.InputNode;
import net.pttheta.loveandwar.gun.content.MagazineDef;
import net.pttheta.loveandwar.gun.content.SoundDef;
import net.pttheta.loveandwar.gun.content.stat.ModifierSource;
import net.pttheta.loveandwar.gun.content.stat.StatResolver;
import net.pttheta.loveandwar.gun.network.SGunSound;
import net.pttheta.loveandwar.item.ModDataComponents;
import net.pttheta.loveandwar.item.custom.AmmoPouchContents;
import net.pttheta.loveandwar.network.ModMessages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GunEngine {
    private static final Logger LOGGER = LoggerFactory.getLogger("createloveandwar/gun-runtime");

    static void diag(String message, Object... args) {
        if (Config.GUN_DIAGNOSTICS != null && (Boolean)Config.GUN_DIAGNOSTICS.get()) {
            LOGGER.info(message, args);
        } else {
            LOGGER.debug(message, args);
        }
    }

    private GunEngine() {
    }

    public static void handleInput(ServerPlayer player, ItemStack gunStack, InteractionHand hand, String inputType, boolean pressed) {
        if (!pressed) {
            if ("Fire1".equals(inputType)) {
                GunActionState state = (GunActionState)gunStack.getOrDefault(ModDataComponents.GUN_ACTION_STATE, GunActionState.IDLE);
                gunStack.set(ModDataComponents.GUN_ACTION_STATE, state.released());
            }
        } else {
            Optional<GunDef> defOpt = GunLookup.gunDef(gunStack);
            if (defOpt.isEmpty()) {
                if (gunStack.getItem() instanceof GunItem) {
                    diag(
                        "'{}' has no matching GunDef (registry path must equal a guns/*.json filename) - {} ignored", GunLookup.contentKey(gunStack), inputType
                    );
                }
            } else {
                GunDef def = defOpt.get();
                Optional<InputHandler> handler = def.inputHandlers().stream().filter(h -> h.inputType().equals(inputType)).findFirst();
                if (handler.isEmpty()) {
                    diag("Gun '{}' has no inputHandlers entry for inputType '{}'", GunLookup.contentKey(gunStack), inputType);
                } else {
                    GunActionState state = (GunActionState)gunStack.getOrDefault(ModDataComponents.GUN_ACTION_STATE, GunActionState.IDLE);
                    GunAttachments attachments = (GunAttachments)gunStack.getOrDefault(ModDataComponents.GUN_ATTACHMENTS, GunAttachments.EMPTY);
                    AmmoPouchContents rounds = (AmmoPouchContents)gunStack.getOrDefault(ModDataComponents.GUN_LOADED_ROUNDS, AmmoPouchContents.EMPTY);
                    Optional<GunEngine.Resolved> resolved = resolveNode(def, attachments, state, rounds, handler.get().nodes(), inputType, Optional.empty());
                    if (resolved.isPresent() && heldTriggerFallthrough(def, resolved.get(), inputType, state)) {
                        diag(
                            "Gun '{}': '{}' needs a fresh Fire1 press, not the held one that fired the last round",
                            GunLookup.contentKey(gunStack),
                            resolved.get().groupKey()
                        );
                    } else {
                        if (resolved.isPresent()) {
                            tryTrigger(player, gunStack, def, resolved.get(), attachments, state, rounds);
                        } else if (LOGGER.isDebugEnabled()) {
                            diag(
                                "Gun '{}': no node under inputType '{}' resolved to a satisfied action group (out of ammo / busy / no attachment installed / failed modalCheck are the usual reasons)",
                                GunLookup.contentKey(gunStack),
                                inputType
                            );
                        }
                    }
                }
            }
        }
    }

    public static Optional<ActionGroup> predictStartedGroup(ItemStack gunStack, String inputType, long gameTime) {
        Optional<GunDef> defOpt = GunLookup.gunDef(gunStack);
        if (defOpt.isEmpty()) {
            return Optional.empty();
        } else {
            GunDef def = defOpt.get();
            Optional<InputHandler> handler = def.inputHandlers().stream().filter(h -> h.inputType().equals(inputType)).findFirst();
            if (handler.isEmpty()) {
                return Optional.empty();
            } else {
                GunActionState state = (GunActionState)gunStack.getOrDefault(ModDataComponents.GUN_ACTION_STATE, GunActionState.IDLE);
                GunAttachments attachments = (GunAttachments)gunStack.getOrDefault(ModDataComponents.GUN_ATTACHMENTS, GunAttachments.EMPTY);
                AmmoPouchContents rounds = (AmmoPouchContents)gunStack.getOrDefault(ModDataComponents.GUN_LOADED_ROUNDS, AmmoPouchContents.EMPTY);
                Optional<GunEngine.Resolved> resolved = resolveNode(def, attachments, state, rounds, handler.get().nodes(), inputType, Optional.empty());
                if (!resolved.isEmpty() && !heldTriggerFallthrough(def, resolved.get(), inputType, state)) {
                    Optional<ActionGroup> groupOpt = resolveActionGroup(def, resolved.get());
                    if (groupOpt.isEmpty()) {
                        return Optional.empty();
                    } else {
                        ActionGroup group = groupOpt.get();
                        GunFireMode mode = GunFireMode.of(group.repeatMode());
                        if (mode == GunFireMode.TOGGLE) {
                            return Optional.empty();
                        } else {
                            boolean firesRound = group.actions().stream().anyMatch(a -> "Shoot".equals(a.actionType()));
                            if (firesRound && mode == GunFireMode.SEMI_AUTO && state.waitingForRelease()) {
                                return Optional.empty();
                            } else if (firesRound && gameTime < state.cooldownUntilGameTime()) {
                                return Optional.empty();
                            } else {
                                if (isReloadStart(def, group.key()) && !def.magazines().isEmpty()) {
                                    Optional<MagazineDef> mag = GunLookup.resolveMagazineForSlot(def.magazines().get(0));
                                    if (mag.isEmpty() || rounds.items().size() >= mag.get().numRounds()) {
                                        return Optional.empty();
                                    }
                                }

                                return Optional.of(group);
                            }
                        }
                    }
                } else {
                    return Optional.empty();
                }
            }
        }
    }

    public static Optional<ActionGroup> predictToggledGroup(ItemStack gunStack, String inputType) {
        Optional<GunDef> defOpt = GunLookup.gunDef(gunStack);
        if (defOpt.isEmpty()) {
            return Optional.empty();
        } else {
            GunDef def = defOpt.get();
            Optional<InputHandler> handler = def.inputHandlers().stream().filter(h -> h.inputType().equals(inputType)).findFirst();
            if (handler.isEmpty()) {
                return Optional.empty();
            } else {
                GunActionState state = (GunActionState)gunStack.getOrDefault(ModDataComponents.GUN_ACTION_STATE, GunActionState.IDLE);
                GunAttachments attachments = (GunAttachments)gunStack.getOrDefault(ModDataComponents.GUN_ATTACHMENTS, GunAttachments.EMPTY);
                AmmoPouchContents rounds = (AmmoPouchContents)gunStack.getOrDefault(ModDataComponents.GUN_LOADED_ROUNDS, AmmoPouchContents.EMPTY);
                Optional<GunEngine.Resolved> resolved = resolveNode(def, attachments, state, rounds, handler.get().nodes(), inputType, Optional.empty());
                return resolved.isEmpty()
                    ? Optional.empty()
                    : resolveActionGroup(def, resolved.get()).filter(group -> GunFireMode.of(group.repeatMode()) == GunFireMode.TOGGLE);
            }
        }
    }

    public static void tick(ServerPlayer player, ItemStack gunStack) {
        if (player.tickCount % 10 == 0) {
            updateReserveCount(player, gunStack);
        }

        GunActionState state = (GunActionState)gunStack.getOrDefault(ModDataComponents.GUN_ACTION_STATE, GunActionState.IDLE);
        if (!state.activeGroup().isEmpty()) {
            Optional<GunDef> defOpt = GunLookup.gunDef(gunStack);
            if (!defOpt.isEmpty()) {
                GunActionState ticked = state.tickedGroup();
                if (ticked.groupTicksElapsed() < ticked.groupTotalTicks()) {
                    gunStack.set(ModDataComponents.GUN_ACTION_STATE, ticked);
                } else {
                    if (!ticked.pendingReloadGroups().isEmpty()) {
                        GunReload.advance(player, gunStack, defOpt.get(), ticked);
                    } else {
                        gunStack.set(ModDataComponents.GUN_ACTION_STATE, ticked.idled());
                    }
                }
            }
        }
    }

    private static Optional<GunEngine.Resolved> resolveNode(
        GunDef def,
        GunAttachments attachments,
        GunActionState state,
        AmmoPouchContents rounds,
        List<InputNode> nodes,
        String inputType,
        Optional<AttachmentDef> context
    ) {
        for (InputNode node : nodes) {
            if (node.modalCheck().isEmpty() || modalCheckPasses(def, state, node.modalCheck())) {
                if (node.deferToAttachment()) {
                    String category = GunAttachments.category(node.attachmentType());
                    List<ItemStack> slotStacks = attachments.forCategory(category);
                    boolean claimed = false;
                    if (node.attachmentIndex() < slotStacks.size()) {
                        Optional<AttachmentDef> attDef = GunLookup.attachmentDef(slotStacks.get(node.attachmentIndex()));
                        Optional<InputHandler> overrideHandler = attDef.flatMap(
                            ad -> ad.handlerOverrides().stream().filter(h -> h.inputType().equals(inputType)).findFirst()
                        );
                        if (overrideHandler.isPresent()) {
                            claimed = true;
                            Optional<GunEngine.Resolved> r = resolveNode(def, attachments, state, rounds, overrideHandler.get().nodes(), inputType, attDef);
                            if (r.isPresent()) {
                                return r;
                            }
                        }
                    }

                    if (claimed && !node.andContinueEvaluating()) {
                        return Optional.empty();
                    }
                } else {
                    String key = node.actionGroupToTrigger();
                    if (!key.isEmpty()) {
                        GunEngine.Resolved candidate = new GunEngine.Resolved(key, context);
                        if (isSatisfied(def, candidate, rounds, state)) {
                            return Optional.of(candidate);
                        }
                    }
                }
            }
        }

        return Optional.empty();
    }

    private static boolean isSatisfied(GunDef def, GunEngine.Resolved candidate, AmmoPouchContents rounds, GunActionState state) {
        Optional<ActionGroup> groupOpt = resolveActionGroup(def, candidate);
        if (groupOpt.isEmpty()) {
            LOGGER.warn(
                "inputHandlers node references undefined action group '{}' (not present in actionGroups[] or the resolved attachment's actionOverrides[])",
                candidate.groupKey()
            );
            return false;
        } else {
            ActionGroup group = groupOpt.get();
            boolean needsAmmo = group.actions().stream().anyMatch(a -> "Shoot".equals(a.actionType()));
            if (needsAmmo && rounds.isEmpty()) {
                diag("Action group '{}' needs ammo but GUN_LOADED_ROUNDS is empty", group.key());
                return false;
            } else {
                GunFireMode fireMode = GunFireMode.of(group.repeatMode());
                boolean reentrantFire = needsAmmo && state.activeGroup().equals(group.key());
                boolean reloadOverFire = isReloadStart(def, group.key()) && !isReloadGroup(def, state.activeGroup());
                if (fireMode != GunFireMode.TOGGLE && !reentrantFire && !reloadOverFire && state.busy()) {
                    diag("Action group '{}' blocked: gun is busy (mid-action or mid-reload)", group.key());
                    return false;
                } else {
                    return true;
                }
            }
        }
    }

    private static boolean heldTriggerFallthrough(GunDef def, GunEngine.Resolved resolved, String inputType, GunActionState state) {
        return "Fire1".equals(inputType) && state.waitingForRelease()
            ? resolveActionGroup(def, resolved).map(g -> g.actions().stream().noneMatch(a -> "Shoot".equals(a.actionType()))).orElse(false)
            : false;
    }

    private static boolean isReloadStart(GunDef def, String key) {
        return def.reloads().stream().anyMatch(rd -> rd.startActionKey().equals(key));
    }

    private static boolean isReloadGroup(GunDef def, String key) {
        return !key.isEmpty()
            && def.reloads()
                .stream()
                .anyMatch(
                    rd -> key.equals(rd.startActionKey())
                            || key.equals(rd.ejectActionKey())
                            || key.equals(rd.loadOneActionKey())
                            || key.equals(rd.endActionKey())
                );
    }

    private static Optional<ActionGroup> resolveActionGroup(GunDef def, GunEngine.Resolved resolved) {
        if (resolved.context().isPresent()) {
            Optional<ActionGroup> override = resolved.context().get().actionOverrides().stream().filter(g -> g.key().equals(resolved.groupKey())).findFirst();
            if (override.isPresent()) {
                return override;
            }
        }

        return def.actionGroups().stream().filter(g -> g.key().equals(resolved.groupKey())).findFirst();
    }

    private static boolean modalCheckPasses(GunDef def, GunActionState state, String modalCheck) {
        int sep = modalCheck.indexOf(58);
        if (sep < 0) {
            return true;
        } else {
            String key = modalCheck.substring(0, sep);
            String expected = modalCheck.substring(sep + 1);
            return currentModeValue(def, state, key).equals(expected);
        }
    }

    private static String currentModeValue(GunDef def, GunActionState state, String key) {
        String stored = state.modeValues().get(key);
        return stored != null
            ? stored
            : def.modes().stream().filter(m -> m.key().equals(key)).findFirst().map(m -> m.values().isEmpty() ? "" : m.values().get(0)).orElse("");
    }

    private static void tryTrigger(
        ServerPlayer player,
        ItemStack gunStack,
        GunDef def,
        GunEngine.Resolved resolved,
        GunAttachments attachments,
        GunActionState state,
        AmmoPouchContents rounds
    ) {
        Optional<ActionGroup> groupOpt = resolveActionGroup(def, resolved);
        if (groupOpt.isEmpty()) {
            LOGGER.warn("tryTrigger called with unresolvable action group '{}'", resolved.groupKey());
        } else {
            ActionGroup group = groupOpt.get();
            GunFireMode mode = GunFireMode.of(group.repeatMode());
            if (mode == GunFireMode.TOGGLE) {
                boolean turningOn = !state.activeToggles().contains(group.key());
                gunStack.set(ModDataComponents.GUN_ACTION_STATE, state.withToggle(group.key(), turningOn));
                if (turningOn) {
                    runImmediateActions(player, gunStack, def, group, attachments);
                }
            } else {
                boolean firesRound = group.actions().stream().anyMatch(a -> "Shoot".equals(a.actionType()));
                if (mode == GunFireMode.SEMI_AUTO && firesRound && state.waitingForRelease()) {
                    diag("Action group '{}' blocked: SemiAuto already fired for this press (release and re-press Fire1)", group.key());
                } else {
                    long now = player.level().getGameTime();
                    if (firesRound && now < state.cooldownUntilGameTime()) {
                        diag("Action group '{}' blocked: repeatDelay cooldown ({} ticks remaining)", group.key(), state.cooldownUntilGameTime() - now);
                    } else {
                        Optional<GunDef.ReloadDef> reloadDef = def.reloads().stream().filter(rd -> rd.startActionKey().equals(group.key())).findFirst();
                        if (reloadDef.isPresent()) {
                            GunReload.start(player, gunStack, def, reloadDef.get(), state);
                        } else {
                            if (mode == GunFireMode.BURST_FIRE) {
                                int remaining = state.burstRemaining() > 0 ? state.burstRemaining() : Math.max(1, group.repeatCount());
                                if (remaining <= 0) {
                                    diag("Action group '{}' blocked: no burst shots remaining", group.key());
                                    return;
                                }

                                state = state.withBurstRemaining(remaining - 1);
                            }

                            int totalTicks = groupDurationTicks(group);
                            GunActionState next = state.withGroup(group.key(), totalTicks, List.of());
                            if (firesRound) {
                                next = next.withCooldown(now + (long)Math.round(group.repeatDelay() * 20.0F));
                            }

                            if (mode == GunFireMode.SEMI_AUTO && firesRound) {
                                next = next.withWaitingForRelease(true);
                            }

                            gunStack.set(ModDataComponents.GUN_ACTION_STATE, next);
                            runImmediateActions(player, gunStack, def, group, attachments);
                        }
                    }
                }
            }
        }
    }

    static int groupDurationTicks(ActionGroup group) {
        int max = 0;

        for (ActionDef action : group.actions()) {
            max = Math.max(max, action.delay() + Math.round(action.duration() * 20.0F));
        }

        return max;
    }

    public static void debugFireOnce(ServerPlayer player) {
        ItemStack gunStack = player.getMainHandItem();
        Optional<GunDef> defOpt = GunLookup.gunDef(gunStack);
        if (!defOpt.isEmpty()) {
            GunDef def = defOpt.get();
            ActionGroup group = def.actionGroups()
                .stream()
                .filter(g -> g.actions().stream().anyMatch(a -> "Shoot".equals(a.actionType())))
                .findFirst()
                .orElse(null);
            if (group != null) {
                findMagazineDef(player, def).ifPresent(mag -> {
                    AmmoPouchContents loaded = (AmmoPouchContents)gunStack.getOrDefault(ModDataComponents.GUN_LOADED_ROUNDS, AmmoPouchContents.EMPTY);
                    if (loaded.items().size() < Math.max(1, mag.numRounds())) {
                        ItemStack round = loaded.items().isEmpty() ? debugRoundFor(player, mag) : loaded.items().get(0).copyWithCount(1);
                        if (!round.isEmpty()) {
                            List<ItemStack> filled = new ArrayList<>(loaded.items());

                            while (filled.size() < Math.max(1, mag.numRounds())) {
                                filled.add(round.copyWithCount(1));
                            }

                            gunStack.set(ModDataComponents.GUN_LOADED_ROUNDS, new AmmoPouchContents(filled));
                        }
                    }
                });
                runImmediateActions(
                    player, gunStack, def, group, (GunAttachments)gunStack.getOrDefault(ModDataComponents.GUN_ATTACHMENTS, GunAttachments.EMPTY)
                );
            }
        }
    }

    private static ItemStack debugRoundFor(ServerPlayer player, MagazineDef mag) {
        for (ItemStack s : player.getInventory().items) {
            if (!s.isEmpty() && GunLookup.matchesBullet(mag.matchingBullets(), s)) {
                return s.copyWithCount(1);
            }
        }

        return ItemStack.EMPTY;
    }

    private static void runImmediateActions(ServerPlayer player, ItemStack gunStack, GunDef def, ActionGroup group, GunAttachments attachments) {
        List<ModifierSource> sources = RealisticDamage.apply(GunLookup.contentKey(gunStack), group, StatSources.forFiring(def, group, attachments));

        for (ActionDef action : group.actions()) {
            String var8 = action.actionType();
            switch (var8) {
                case "Shoot":
                    doShoot(player, gunStack, sources);
                    break;
                case "EjectCasing":
                    doEjectCasing(player, def);
                    break;
                case "PlaySound":
                    doPlaySound(player, action);
                    break;
                case "SwitchMode":
                    doSwitchMode(gunStack, def, group);
                    break;
                case "SpawnParticle":
                    doSpawnParticle(player);
            }
        }
    }

    static void runImmediateSounds(ServerPlayer player, GunDef def, ActionGroup group) {
        for (ActionDef action : group.actions()) {
            if ("PlaySound".equals(action.actionType())) {
                doPlaySound(player, action);
            } else if ("EjectCasing".equals(action.actionType())) {
                doEjectCasing(player, def);
            }
        }
    }

    private static void doShoot(ServerPlayer player, ItemStack gunStack, List<ModifierSource> sources) {
        AmmoPouchContents rounds = (AmmoPouchContents)gunStack.getOrDefault(ModDataComponents.GUN_LOADED_ROUNDS, AmmoPouchContents.EMPTY);
        if (!rounds.isEmpty()) {
            ItemStack round = rounds.items().get(0);
            List<ItemStack> remaining = new ArrayList<>(rounds.items().subList(1, rounds.items().size()));
            gunStack.set(ModDataComponents.GUN_LOADED_ROUNDS, new AmmoPouchContents(remaining));
            diag("SHOT fired, {} rounds left", remaining.size());
            GunLookup.bulletDef(round).ifPresent(bullet -> GunBallistics.fire(player, bullet, sources, GunLookup.contentKey(gunStack)));
        }
    }

    private static void doSpawnParticle(ServerPlayer player) {
    }

    private static void doEjectCasing(ServerPlayer player, GunDef def) {
        findMagazineDef(player, def)
            .ifPresent(
                mag -> {
                    if (mag.ejectCasings() && !mag.spawnBulletCasing().isEmpty()) {
                        Config.CasingMode mode = Config.EJECT_CASINGS == null ? Config.CasingMode.ITEM : (Config.CasingMode)Config.EJECT_CASINGS.get();
                        if (mode != Config.CasingMode.NONE) {
                            ResourceLocation itemId = parseRL(mag.spawnBulletCasing());
                            BuiltInRegistries.ITEM
                                .getOptional(itemId)
                                .ifPresent(
                                    casingItem -> {
                                        ItemStack casing = new ItemStack(casingItem);
                                        Vec3 look = player.getLookAngle();
                                        Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
                                        Vec3 at = player.getEyePosition()
                                            .add(look.multiply(1.0, 0.0, 1.0).normalize().scale(0.5))
                                            .add(right.scale(0.6))
                                            .add(0.0, -0.9, 0.0);
                                        double vx = right.x * 0.15 + ((double)player.getRandom().nextFloat() - 0.5) * 0.05;
                                        double vy = 0.15 + (double)player.getRandom().nextFloat() * 0.05;
                                        double vz = right.z * 0.15 + ((double)player.getRandom().nextFloat() - 0.5) * 0.05;
                                        if (mode == Config.CasingMode.PARTICLE) {
                                            ((ServerLevel)player.level())
                                                .sendParticles(new ItemParticleOption(ParticleTypes.ITEM, casing), at.x, at.y, at.z, 1, vx, vy, vz, 0.0);
                                        } else {
                                            ItemEntity entity = new ItemEntity(player.level(), at.x, at.y, at.z, casing);
                                            entity.setDeltaMovement(vx, vy, vz);
                                            player.level().addFreshEntity(entity);
                                            if (player.level() instanceof ServerLevel serverLevel) {
                                                CasingLifetime.track(serverLevel, entity);
                                            }
                                        }
                                    }
                                );
                        }
                    }
                }
            );
    }

    private static void doPlaySound(ServerPlayer player, ActionDef action) {
        for (SoundDef sound : action.sounds()) {
            if (!sound.sound().isEmpty()) {
                ResourceLocation id = parseRL(sound.sound());
                BuiltInRegistries.SOUND_EVENT
                    .getOptional(id)
                    .ifPresent(
                        event -> {
                            float pitch = sound.minPitchMultiplier()
                                + player.getRandom().nextFloat() * (sound.maxPitchMultiplier() - sound.minPitchMultiplier());
                            if (player.level() instanceof ServerLevel serverLevel) {
                                float maxRange = Math.max(sound.maxRange(), 1.0F);
                                ModMessages.sendToNearbyPlayers(
                                    new SGunSound(player.position(), id, sound.minVolume(), sound.maxVolume(), pitch, maxRange),
                                    serverLevel,
                                    player.getX(),
                                    player.getY(),
                                    player.getZ(),
                                    (double)maxRange
                                );
                            }
                        }
                    );
            }
        }
    }

    private static void doSwitchMode(ItemStack gunStack, GunDef def, ActionGroup group) {
        String modeKey = StatResolver.resolveOverride("mode", "", List.of(ModifierSource.of("group", group.modifiers())));
        if (!modeKey.isEmpty()) {
            Optional<GunDef.ModeEntry> entry = def.modes().stream().filter(m -> m.key().equals(modeKey)).findFirst();
            if (!entry.isEmpty() && !entry.get().values().isEmpty()) {
                GunActionState state = (GunActionState)gunStack.getOrDefault(ModDataComponents.GUN_ACTION_STATE, GunActionState.IDLE);
                List<String> values = entry.get().values();
                String current = state.modeValues().getOrDefault(modeKey, values.get(0));
                int idx = values.indexOf(current);
                String next = values.get((idx + 1) % values.size());
                GunActionState nextState = state.withMode(modeKey, next);
                if ("iron_sight".equals(modeKey) && state.activeToggles().stream().anyMatch(t -> t.startsWith("ads"))) {
                    String candidateAds = "ads_" + next;
                    if (def.actionGroups().stream().anyMatch(g -> g.key().equals(candidateAds))) {
                        nextState = nextState.withToggle(candidateAds, true);
                    }
                }
                gunStack.set(ModDataComponents.GUN_ACTION_STATE, nextState);
            }
        }
    }

    private static void updateReserveCount(ServerPlayer player, ItemStack gunStack) {
        Optional<GunDef> defOpt = GunLookup.gunDef(gunStack);
        Optional<MagazineDef> magOpt = defOpt.flatMap(def -> findMagazineDef(player, def));
        int reserve = magOpt.<Integer>map(mag -> GunReload.countMatchingBullets(player, mag)).orElse(0);
        if ((Integer)gunStack.getOrDefault(ModDataComponents.GUN_RESERVE_ROUNDS, -1) != reserve) {
            gunStack.set(ModDataComponents.GUN_RESERVE_ROUNDS, reserve);
        }
    }

    static Optional<MagazineDef> findMagazineDef(ServerPlayer player, GunDef def) {
        return def.magazines().isEmpty() ? Optional.empty() : GunLookup.resolveMagazineForSlot(def.magazines().get(0));
    }

    private static ResourceLocation parseRL(String s) {
        return s.indexOf(58) >= 0 ? ResourceLocation.parse(s) : ResourceLocation.withDefaultNamespace(s);
    }

    public static void tryInstallOrRemoveAttachment(ServerPlayer player, ItemStack gunStack, InteractionHand hand) {
        Optional<GunDef> defOpt = GunLookup.gunDef(gunStack);
        if (!defOpt.isEmpty()) {
            GunDef def = defOpt.get();
            InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack otherStack = player.getItemInHand(other);
            GunAttachments attachments = (GunAttachments)gunStack.getOrDefault(ModDataComponents.GUN_ATTACHMENTS, GunAttachments.EMPTY);
            if (!otherStack.isEmpty()) {
                Optional<AttachmentDef> attDefOpt = GunLookup.attachmentDef(otherStack);
                if (attDefOpt.isEmpty()) {
                    return;
                }

                String category = GunAttachments.category(attDefOpt.get().attachmentType());
                GunDef.AttachmentSlot slot = GunLookup.slotFor(def.attachmentSlots(), category);
                List<ItemStack> current = attachments.forCategory(category);
                if (current.size() >= slot.numAttachmentSlots() || !GunLookup.matchesAttachmentSlot(slot, category, otherStack)) {
                    return;
                }

                List<ItemStack> next = new ArrayList<>(current);
                next.add(otherStack.copyWithCount(1));
                gunStack.set(ModDataComponents.GUN_ATTACHMENTS, attachments.with(category, next));
                otherStack.shrink(1);
            } else {
                for (String category : new String[]{"generic", "scope", "stock", "grip", "barrel"}) {
                    List<ItemStack> current = attachments.forCategory(category);
                    if (!current.isEmpty()) {
                        List<ItemStack> next = new ArrayList<>(current);
                        ItemStack removed = next.remove(next.size() - 1);
                        gunStack.set(ModDataComponents.GUN_ATTACHMENTS, attachments.with(category, next));
                        player.getInventory().placeItemBackInInventory(removed);
                        return;
                    }
                }
            }
        }
    }

    private static record Resolved(String groupKey, Optional<AttachmentDef> context) {
    }
}
