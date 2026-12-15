package dev.nocturne.client.mixin;

import dev.nocturne.client.module.utility.MerchantScreenAccess;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MerchantScreen.class)
public abstract class MerchantScreenMixin extends AbstractContainerScreen<MerchantMenu> implements MerchantScreenAccess {
	@Shadow
	private int shopItem;
	@Shadow
	int scrollOff;
	@Unique
	private boolean nocturne$picked;

	protected MerchantScreenMixin(MerchantMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Shadow
	private void postButtonClick() {
		throw new AssertionError();
	}

	@Inject(method = "postButtonClick", at = @At("HEAD"))
	private void nocturne$picked(CallbackInfo ci) {
		nocturne$picked = true;
	}

	@Override
	public int nocturne$selectedOffer() {
		return nocturne$picked ? shopItem : -1;
	}

	@Override
	public int nocturne$scrollOff() {
		return scrollOff;
	}

	@Override
	public int nocturne$left() {
		return leftPos;
	}

	@Override
	public int nocturne$top() {
		return topPos;
	}

	@Override
	public void nocturne$selectOffer() {
		postButtonClick();
	}
}
