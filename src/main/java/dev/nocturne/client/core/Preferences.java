package dev.nocturne.client.core;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.keybind.Bind;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.module.setting.SettingGroup;
import org.lwjgl.glfw.GLFW;

/** Client-wide preferences, stored in every profile. */
public final class Preferences extends SettingGroup {
	public final BoolSetting performanceMode = bool("performance_mode", false);
	public final EnumSetting<Lang.Language> language = choice("language", Lang.Language.ENGLISH);
	public final KeySetting clickGuiKey = key("clickgui_key", Bind.key(GLFW.GLFW_KEY_RIGHT_SHIFT), KeySetting.Mode.TOGGLE);
	public final KeySetting hudEditorKey = key("hud_editor_key", Bind.NONE, KeySetting.Mode.TOGGLE);
	public final BoolSetting notifications = bool("notifications", true);
	public final BoolSetting autoSave = bool("auto_save", true);
	public final BoolSetting pauseSingleplayer = bool("pause_singleplayer", false);
	public final BoolSetting customMainMenu = bool("custom_main_menu", true);
	public final BoolSetting voyage = bool("voyage", true);
	public final BoolSetting hudChatEditing = bool("hud_chat_editing", true);

	public Preferences() {
		super("nocturne.preferences");
	}
}
