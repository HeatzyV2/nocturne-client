package dev.nocturne.client.mixin;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.ProfileResult;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the account switcher replace the session without restarting the game. */
@Mixin(Minecraft.class)
public interface MinecraftSessionAccessor {
	@Mutable
	@Accessor("user")
	void nocturne$setUser(User user);

	@Mutable
	@Accessor("userApiService")
	void nocturne$setUserApiService(UserApiService service);

	@Mutable
	@Accessor("profileKeyPairManager")
	void nocturne$setProfileKeyPairManager(ProfileKeyPairManager manager);

	@Mutable
	@Accessor("profileFuture")
	void nocturne$setProfileFuture(CompletableFuture<ProfileResult> future);

	@Mutable
	@Accessor("userPropertiesFuture")
	void nocturne$setUserPropertiesFuture(CompletableFuture<UserApiService.UserProperties> future);

	@Accessor("reportingContext")
	void nocturne$setReportingContext(ReportingContext context);
}
