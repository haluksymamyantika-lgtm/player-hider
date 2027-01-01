package com.example.playerhider.mixin;

import com.example.playerhider.PlayerHider;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityMixin {
	@Inject(method = "spawnSprintingParticles", at = @At("HEAD"), cancellable = true)
	private void playerhider$noSprintParticles(CallbackInfo ci) {
		if (PlayerHider.isHidden((Entity) (Object) this)) {
			ci.cancel();
		}
	}
}
