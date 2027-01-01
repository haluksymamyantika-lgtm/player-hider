package com.example.playerhider.mixin;

import com.example.playerhider.PlayerHider;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Predicate;

/** Celownik pomija ukrytych graczy. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@ModifyArg(
			method = "findCrosshairTarget",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/projectile/ProjectileUtil;raycast(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Box;Ljava/util/function/Predicate;D)Lnet/minecraft/util/hit/EntityHitResult;"),
			index = 4
	)
	private Predicate<Entity> playerhider$ignoreHidden(Predicate<Entity> original) {
		return original.and(entity -> !PlayerHider.isHidden(entity));
	}
}
