package com.mikarific.nonethertravel.mixins;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.BlockUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Mixin(NetherPortalBlock.class)
public class NetherPortalBlockMixin {
    @Unique private static Set<ServerPlayer> getPlayersRidingEntity(Entity entity) {
        Set<ServerPlayer> players = StreamSupport.stream(entity.getIndirectPassengers().spliterator(), false).toList().stream().filter(e -> e instanceof ServerPlayer).map(e -> (ServerPlayer)e).collect(Collectors.toSet());
        if (entity instanceof ServerPlayer) players.add((ServerPlayer)entity);
        return players;
    }

    @Inject(method = "createDimensionTransition", at = @At("RETURN"), cancellable = true)
    private static void changeTeleportPosition(ServerLevel newLevel, BlockUtil.FoundRectangle foundRectangle, Direction.Axis portalAxis, Vec3 offset, Entity entity, TeleportTransition.PostTeleportTransition postTeleportTransition, CallbackInfoReturnable<TeleportTransition> cir) {
        System.out.println("TEST1");

        boolean leavingNether = newLevel.dimension() == Level.OVERWORLD;
        if (!leavingNether) return;

        System.out.println("TEST2");

        if (entity instanceof ThrownEnderpearl) {
            cir.setReturnValue(null);
            cir.cancel();
            return;
        }

        System.out.println("TEST3");

        Set<ServerPlayer> players = getPlayersRidingEntity(entity);
        if (players.isEmpty()) return;
        if (players.size() > 1) {
            cir.setReturnValue(null);
            cir.cancel();
            return;
        }

        System.out.println("TEST4");

        ServerPlayer player = players.iterator().next();
        Vec3 enteredNetherPos = ((ServerPlayerAccessor) player).getEnteredNetherPosition();
        if (enteredNetherPos == null) return;

        System.out.println("TEST5");

        TeleportTransition oldTarget = cir.getReturnValue();
        Vec3 oldPos = oldTarget.position();
        boolean closeEnough = oldPos.x() > enteredNetherPos.x() - 8 && oldPos.x() < enteredNetherPos.x() + 8 && oldPos.z() > enteredNetherPos.z() - 8 && oldPos.z() < enteredNetherPos.z() + 8;
        if (closeEnough) return;

        System.out.println("TEST6");

        cir.setReturnValue(new TeleportTransition(oldTarget.newLevel(), enteredNetherPos, oldTarget.deltaMovement(), oldTarget.yRot(), oldTarget.xRot(), oldTarget.postTeleportTransition()));
    }
}
