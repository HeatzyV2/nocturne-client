package dev.nocturne.tags.mixin;

import com.mojang.brigadier.suggestion.Suggestions;
import dev.nocturne.tags.sync.HierarchySyncManager;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientSuggestionProvider.class)
public class ClientCommandSourceMixin {
   @Inject(method = "completeCustomSuggestions", at = @At("HEAD"), cancellable = true)
   private void interceptHierarchyProbeSuggestions(int completionId, Suggestions suggestions, CallbackInfo ci) {
      if (HierarchySyncManager.getInstance().onCommandSuggestionsReceived(completionId, suggestions)) {
         ci.cancel();
      }
   }
}
