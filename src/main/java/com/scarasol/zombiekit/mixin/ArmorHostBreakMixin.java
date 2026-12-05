package com.scarasol.zombiekit.mixin;

import com.scarasol.zombiekit.event.ArmorAttachmentEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.function.Consumer;

/** 原版已经判定损毁、减少栈数量之前，返还宿主的直接子件。 */
@Mixin(ItemStack.class)
public abstract class ArmorHostBreakMixin {
    @Inject(method = "hurtAndBreak", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private <T extends LivingEntity> void returnAttachments(int amount, T wearer, Consumer<T> callback, CallbackInfo ci) {
        ArmorAttachmentEvents.returnChildren(wearer, (ItemStack)(Object)this);
    }
}
