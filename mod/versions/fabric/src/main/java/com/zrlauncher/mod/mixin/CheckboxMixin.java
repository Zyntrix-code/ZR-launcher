//#if MC >= 1.14
package com.zrlauncher.mod.mixin;

import com.zrlauncher.mod.Compat;
import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.style.Skin;
import com.zrlauncher.mod.GfxImpl;
//#if MC >= 26.3
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
//#elif MC >= 1.21.6
import com.mojang.blaze3d.pipeline.RenderPipeline;
//#elif MC >= 1.21.2
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
//#endif
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vanilla checkboxes: Zr box and check mark. */
@Mixin(Checkbox.class)
abstract class CheckboxMixin {
	//#if MC >= 1.21.2
	@Redirect(
			//#if MC >= 1.21.11
			method = "extractContents",
			//#else
			method = "extractWidgetRenderState",
			//#endif
			at = @At(value = "INVOKE", target = Compat.BLIT_SPRITE_TINTED, ordinal = 0))
	//#if MC >= 1.21.6
	private void zr$box(GuiGraphicsExtractor g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h, int color) {
	//#else
	private void zr$box(GuiGraphicsExtractor g, Function<Identifier, RenderType> pipeline, Identifier sprite, int x, int y, int w, int h, int color) {
	//#endif
		if (!ZrClient.restyles()) {
			g.blitSprite(pipeline, sprite, x, y, w, h, color);
			return;
		}
		Checkbox box = (Checkbox) (Object) this;
		Skin.checkbox(new GfxImpl(g), ZrClient.style(), x, y, Math.min(w, h), box.selected(), box.isHoveredOrFocused());
	}
	//#elif MC >= 1.20.2
	// 1.20.2 - 1.21.1: the checkbox sprite has no atlas lookup or tint at all.
	@Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = Compat.BLIT_SPRITE, ordinal = 0))
	private void zr$box(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h) {
		if (!ZrClient.restyles()) {
			g.blitSprite(sprite, x, y, w, h);
			return;
		}
		Checkbox box = (Checkbox) (Object) this;
		Skin.checkbox(new GfxImpl(g), ZrClient.style(), x, y, Math.min(w, h), box.selected(), box.isHoveredOrFocused());
	}
	//#elif MC >= 1.20
	// Before 1.20.2 the checkbox has its own texture (no sprite atlas): one plain blit.
	@Redirect(
			method = "extractWidgetRenderState",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
	private void zr$box(GuiGraphicsExtractor g, Identifier sprite, int x, int y, float u, float v, int w, int h, int texW, int texH) {
		if (!ZrClient.restyles()) {
			g.blit(sprite, x, y, u, v, w, h, texW, texH);
			return;
		}
		Checkbox box = (Checkbox) (Object) this;
		Skin.checkbox(new GfxImpl(g), ZrClient.style(), x, y, Math.min(w, h), box.selected(), box.isHoveredOrFocused());
	}
	//#else
	// Before 1.20 the checkbox is one static blit of its own texture (renderButton until 1.19.4 renamed it).
	@Redirect(
			//#if MC >= 1.19.4
			method = "extractWidgetRenderState",
			//#else
			method = "renderButton",
			//#endif
			at = @At(value = "INVOKE",
					//#if MC >= 1.16
					target = "Lnet/minecraft/client/gui/components/Checkbox;blit(Lcom/mojang/blaze3d/vertex/PoseStack;IIFFIIII)V"))
					//#else
					target = "Lnet/minecraft/client/gui/components/Checkbox;blit(IIFFIIII)V"))
					//#endif
	//#if MC >= 1.16
	private void zr$box(com.mojang.blaze3d.vertex.PoseStack pose, int x, int y, float u, float v, int w, int h, int texW, int texH) {
		if (!ZrClient.restyles()) {
			net.minecraft.client.gui.GuiComponent.blit(pose, x, y, u, v, w, h, texW, texH);
			return;
		}
		Checkbox box = (Checkbox) (Object) this;
		Skin.checkbox(GfxImpl.of(pose), ZrClient.style(), x, y, Math.min(w, h), box.selected(), Compat.widgetHovered(box));
	}
	//#else
	private void zr$box(int x, int y, float u, float v, int w, int h, int texW, int texH) {
		if (!ZrClient.restyles()) {
			net.minecraft.client.gui.GuiComponent.blit(x, y, u, v, w, h, texW, texH);
			return;
		}
		Checkbox box = (Checkbox) (Object) this;
		Skin.checkbox(GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack()), ZrClient.style(), x, y, Math.min(w, h), box.selected(), Compat.widgetHovered(box));
	}
	//#endif
	//#endif
}
//#endif
