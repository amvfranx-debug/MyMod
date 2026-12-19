package com.amvfranx.spiderwoman.web;

import com.amvfranx.spiderwoman.SpiderWomanMod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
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
    private static final Map<UUID, WebAttachment> ATTACHMENTS = new HashMap<>();

    private WebSwingHandler() {
    }

    public static InteractionResultHolder<ItemStack> useItem(Player player, Level level, InteractionHand hand) {
        if (!canUse(player, level, hand)) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        return toggle(player)
                ? InteractionResultHolder.success(player.getItemInHand(hand))
                : InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    public static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        if (!canUse(player, level, hand)) {
            return InteractionResult.PASS;
        }
        return toggle(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    private static boolean canUse(Player player, Level level, InteractionHand hand) {
        return !level.isClientSide
                && hand == InteractionHand.MAIN_HAND
                && player.getMainHandItem().isEmpty()
                && player instanceof ServerPlayer
                && SuperpowerUtil.hasSuperpower(player, GWEN_POWER);
    }

    private static boolean toggle(Player player) {
        UUID id = player.getUUID();
        if (ATTACHMENTS.containsKey(id)) {
            ATTACHMENTS.remove(id);
            return true;
        }

        if (!(player instanceof ServerPlayer serverPlayer) || !(serverPlayer.level() instanceof ServerLevel level)) {
            return false;
        }

        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(MAX_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }

        double ropeLength = Math.max(MIN_ROPE_LENGTH, player.position().distanceTo(hit.getLocation()));
        ATTACHMENTS.put(id, new WebAttachment(level, hit.getLocation(), ropeLength));
        return true;
    }

    public static void tick(MinecraftServer server) {
        if (ATTACHMENTS.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<UUID, WebAttachment>> iterator = ATTACHMENTS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, WebAttachment> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive() || !SuperpowerUtil.hasSuperpower(player, GWEN_POWER)) {
                iterator.remove();
                continue;
            }
            if (!tick(player, entry.getValue())) {
                iterator.remove();
            }
        }
    }

    private static boolean tick(ServerPlayer player, WebAttachment attachment) {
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

        if (distance > attachment.ropeLength && distance > 0.001) {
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

    private static void spawnWebParticles(ServerPlayer player, Vec3 anchor) {
        if (player.tickCount % 2 != 0 || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 start = player.getEyePosition().add(0.0, -0.2, 0.0);
        Vec3 delta = anchor.subtract(start);
        for (int i = 1; i <= 10; i++) {
            Vec3 point = start.add(delta.scale(i / 10.0));
            level.sendParticles(ParticleTypes.WHITE_ASH, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private static final class WebAttachment {
        private final ServerLevel level;
        private final Vec3 anchor;
        private double ropeLength;

        private WebAttachment(ServerLevel level, Vec3 anchor, double ropeLength) {
            this.level = level;
            this.anchor = anchor;
            this.ropeLength = ropeLength;
        }
    }
}
