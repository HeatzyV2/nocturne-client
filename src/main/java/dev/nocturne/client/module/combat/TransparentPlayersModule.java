package dev.nocturne.client.module.combat;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Transparent players: other players and their armour are see-through, so a fight stays readable. */
public final class TransparentPlayersModule extends Module {
	private final NumberSetting opacity = settings.number("opacity", 45, 15, 90, 5).unit("%");

	/** Alpha of the armour being submitted, 0 outside of a transparent player. Render thread only. */
	public static int armorAlpha;

	public TransparentPlayersModule() {
		super("transparent_players", ModuleCategory.COMBAT, Icons.USERS, false);
	}

	/** Alpha 1..255 for this entity, 0 to leave it alone. Invisible players stay exactly as invisible as in vanilla. */
	public int alphaFor(Object state) {
		if (!isEnabled() || !(state instanceof AvatarRenderState avatar) || avatar.isInvisible) return 0;
		Minecraft mc = Minecraft.getInstance();
		return mc.player == null || avatar.id == mc.player.getId() ? 0 : Math.round(opacity.floatValue() * 2.55f);
	}
}
