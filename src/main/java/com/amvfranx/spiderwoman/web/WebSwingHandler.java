package com.amvfranx.spiderwoman.web;

import com.amvfranx.spiderwoman.SpiderWomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.threetag.palladium.power.SuperpowerUtil;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class WebSwingHandler {
    private static final ResourceLocation GWEN_POWER = new ResourceLocation(SpiderWomanMod.MOD_ID, "gwen_stacy");
    private static final double MAX_RANGE = 32.0;
    private static final double MIN_ROPE_LENGTH = 1.5;
    private static final double REEL_SPEED = 0.12;
    private static final double ROPE_TOLERANCE = 0.25;
    private static final int SHOT_TICKS = 3;
    private static final int COOLDOWN_TICKS = 5;
    private static final Map<UUID, WebAttachment> ATTACHMENTS = new HashMap<>();
    private static final Map<UUID, WebShot> SHOTS = new HashMap<>();
    private static final Map<UUID, Integer> COOLDOWNS = new HashMap<>();

    private WebSwingHandler() {
    }

    public static InteractionResultHolder<ItemStack> useItem(Player player, Level level, InteractionHand hand) {
        if (!canUse(player, level, hand)) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        return shootBlock(player, (ServerLevel) level)
                ? InteractionResultHolder.success(player.getItemInHand(hand))
                : InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    public static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        if (!canUse(player, level, hand)) {
            return InteractionResult.PASS;
        }
        return shootBlock(player, (ServerLevel) level) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    public static InteractionResult useEntity(Player player, Level level, InteractionHand hand, Entity target, EntityHitResult hitResult) {
        if (!canUse(player, level, hand)) {
            return InteractionResult.PASS;
        }
        return shootEntity(player, (ServerLevel) level, target) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    public static InteractionResult attackBlock(Player player, Level level, InteractionHand hand, BlockPos pos, Direction direction) {
        return release(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    public static InteractionResult attackEntity(Player player, Level level, InteractionHand hand, Entity target, EntityHitResult hitResult) {
        return release(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    private static boolean canUse(Player player, Level level, InteractionHand hand) {
        UUID id = player.getUUID();
        return !level.isClientSide
                && level instanceof ServerLevel
                && hand == InteractionHand.MAIN_HAND
                && player.getMainHandItem().isEmpty()
                && player instanceof ServerPlayer
                && SuperpowerUtil.hasSuperpower(player, GWEN_POWER)
                && !ATTACHMENTS.containsKey(id)
                && !SHOTS.containsKey(id)
                && cooldown(player) == 0;
    }

    private static boolean shootBlock(Player player, ServerLevel level) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(MAX_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        return startShot(player, level, hit.getLocation(), null);
    }

    private static boolean shootEntity(Player player, ServerLevel level, Entity target) {
        if (target == player || target instanceof Player || !target.isAlive()) {
            return false;
        }
        return startShot(player, level, null, target);
    }

    private static boolean startShot(Player player, ServerLevel level, Vec3 anchor, Entity targetEntity) {
        SHOTS.put(player.getUUID(), new WebShot(level, anchor, targetEntity, SHOT_TICKS));
        COOLDOWNS.put(player.getUUID(), COOLDOWN_TICKS);
        return true;
    }

    private static boolean release(Player player) {
        if (player.level().isClientSide) {
            return false;
        }

        UUID id = player.getUUID();
        boolean released = ATTACHMENTS.remove(id) != null;
        if (SHOTS.remove(id) != null) {
            released = true;
        }
        if (released) {
            COOLDOWNS.put(id, COOLDOWN_TICKS);
        }
        return released;
    }

    public static void tick(MinecraftServer server) {
        tickCooldowns();
        tickShots(server);
        tickAttachments(server);
    }

    private static void tickCooldowns() {
        COOLDOWNS.replaceAll((id, value) -> Math.max(0, value - 1));
        COOLDOWNS.entrySet().removeIf(entry -> entry.getValue() == 0);
    }

    private static void tickShots(MinecraftServer server) {
        Iterator<Map.Entry<UUID, WebShot>> iterator = SHOTS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, WebShot> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            WebShot shot = entry.getValue();
            if (player == null || !player.isAlive() || player.level() != shot.level || !SuperpowerUtil.hasSuperpower(player, GWEN_POWER)) {
                iterator.remove();
                continue;
            }

            shot.ticks--;
            spawnShotParticles(player, shot);
            if (shot.ticks > 0) {
                continue;
            }

            Entity target = shot.targetEntity;
            if (target != null && (!target.isAlive() || target.level() != shot.level)) {
                iterator.remove();
                continue;
            }

            Vec3 targetPosition = target != null ? target.position() : shot.anchor;
            double ropeLength = Math.max(MIN_ROPE_LENGTH, player.position().distanceTo(targetPosition));
            ATTACHMENTS.put(entry.getKey(), new WebAttachment(shot.level, shot.anchor, target, ropeLength));
            iterator.remove();
        }
    }

    private static void tickAttachments(MinecraftServer server) {
        Iterator<Map.Entry<UUID, WebAttachment>> iterator = ATTACHMENTS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, WebAttachment> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            WebAttachment attachment = entry.getValue();
            if (player == null || !player.isAlive() || !SuperpowerUtil.hasSuperpower(player, GWEN_POWER)) {
                iterator.remove();
                continue;
            }

            Entity target = attachment.targetEntity;
            if (target != null) {
                if (!target.isAlive() || target.level() != attachment.level || player.position().distanceTo(target.position()) > MAX_RANGE * 1.5) {
                    iterator.remove();
                    continue;
                }
                pullEntity(player, target);
                spawnWebParticles(player, target.position());
                continue;
            }

            if (!tickBlockAttachment(player, attachment)) {
                iterator.remove();
            }
        }
    }

    private static boolean tickBlockAttachment(ServerPlayer player, WebAttachment attachment) {
        if (player.level() != attachment.level) {
            return false;
        }

        if (player.isShiftKeyDown()) {
            attachment.ropeLength = Math.max(MIN_ROPE_LENGTH, attachment.ropeLength - REEL_SPEED);
        }

        Vec3 delta = player.position().subtract(attachment.anchor);
        double distance = delta.length();
        if (distance > MAX_RANGE * 1.5) {
            return false;
        }

        if (distance > attachment.ropeLength + ROPE_TOLERANCE && distance > 0.001) {
            Vec3 direction = delta.scale(1.0 / distance);
            Vec3 motion = player.getDeltaMovement();
            double outwardSpeed = motion.dot(direction);
            if (outwardSpeed > 0.0) {
                player.setDeltaMovement(motion.subtract(direction.scale(outwardSpeed)));
            }

            Vec3 corrected = attachment.anchor.add(direction.scale(attachment.ropeLength));
            if (corrected.distanceTo(player.position()) > 0.05) {
                player.teleportTo(corrected.x, corrected.y, corrected.z);
            }
        }

        spawnWebParticles(player, attachment.anchor);
        return true;
    }

    private static void pullEntity(Player player, Entity target) {
        Vec3 direction = player.position().add(0.0, 1.0, 0.0).subtract(target.position());
        if (direction.lengthSqr() > 0.001) {
            target.setDeltaMovement(direction.normalize().scale(0.45));
        }
    }

    private static int cooldown(Player player) {
        return COOLDOWNS.getOrDefault(player.getUUID(), 0);
    }

    private static void spawnShotParticles(ServerPlayer player, WebShot shot) {
        Vec3 target = shot.targetEntity != null ? shot.targetEntity.position() : shot.anchor;
        if (target == null) {
            return;
        }

        Vec3 start = player.getEyePosition().add(0.0, -0.2, 0.0);
        Vec3 delta = target.subtract(start);
        double progress = 1.0 - shot.ticks / (double) SHOT_TICKS;
        for (int i = 1; i <= 10; i++) {
            Vec3 point = start.add(delta.scale(progress * i / 10.0));
            sendParticle(player, point);
        }
    }

    private static void spawnWebParticles(ServerPlayer player, Vec3 anchor) {
        if (player.tickCount % 2 != 0) {
            return;
        }

        Vec3 start = player.getEyePosition().add(0.0, -0.2, 0.0);
        Vec3 delta = anchor.subtract(start);
        for (int i = 1; i <= 10; i++) {
            Vec3 point = start.add(delta.scale(i / 10.0));
            sendParticle(player, point);
        }
    }

    private static void sendParticle(ServerPlayer player, Vec3 point) {
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.WHITE_ASH, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private static final class WebShot {
        private final ServerLevel level;
        private final Vec3 anchor;
        private final Entity targetEntity;
        private int ticks;

        private WebShot(ServerLevel level, Vec3 anchor, Entity targetEntity, int ticks) {
            this.level = level;
            this.anchor = anchor;
            this.targetEntity = targetEntity;
            this.ticks = ticks;
        }
    }

    private static final class WebAttachment {
        private final ServerLevel level;
        private final Vec3 anchor;
        private final Entity targetEntity;
        private double ropeLength;

        private WebAttachment(ServerLevel level, Vec3 anchor, Entity targetEntity, double ropeLength) {
            this.level = level;
            this.anchor = anchor;
            this.targetEntity = targetEntity;
            this.ropeLength = ropeLength;
        }
    }
}
