package dev.nocturne.client.module.utility;

/** What Easy Villager reads from the vanilla merchant screen (implemented by MerchantScreenMixin). */
public interface MerchantScreenAccess {
	/** The trade the player clicked in this screen, or -1 before the first click. */
	int nocturne$selectedOffer();

	int nocturne$scrollOff();

	int nocturne$left();

	int nocturne$top();

	/** Vanilla's own trade-button action for the selected trade: refills the payment slots and tells the server. */
	void nocturne$selectOffer();
}
