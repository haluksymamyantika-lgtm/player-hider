package com.example.playerhider.mixin;

import com.example.playerhider.PlayerHider;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cząsteczki efektów mikstur oraz jedzenia i niszczonych przedmiotów. */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	@Inject(method = {"tickStatusEffects", "spawnItemParticles"}, at = @At("HEAD"), cancellable = true)
	private void playerhider$noParticles(CallbackInfo ci) {
		if (PlayerHider.isHidden((LivingEntity) (Object) this)) {
			ci.cancel();
		}
	}
}
