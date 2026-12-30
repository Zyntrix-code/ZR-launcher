//#if MC < 1.19.4
package com.zrlauncher.mod.mixin;

import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The Create World screen before 1.19.4, where self-tests and duels make worlds through it. */
@Mixin(CreateWorldScreen.class)
public interface CreateWorldScreenAccess {
	@Invoker("onCreate")
	void zr$create();

	/** The world name box (duel worlds are named so the next duel can clear them away). */
	@Accessor("nameEdit")
	net.minecraft.client.gui.components.EditBox zr$nameEdit();

	@Accessor("commands")
	void zr$setCommands(boolean on);

	@Accessor("commandsChanged")
	void zr$setCommandsChanged(boolean changed);
}
//#endif
