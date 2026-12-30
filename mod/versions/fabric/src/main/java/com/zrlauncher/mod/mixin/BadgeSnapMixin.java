package com.zrlauncher.mod.mixin;

//#if MC >= 1.13
import com.zrlauncher.mod.BadgeTexture;
import com.zrlauncher.mod.TextDrawScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//#if MC >= 1.21.4
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.injection.Coerce;
//#endif
//#if MC >= 1.21.9
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
//#else
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
//#endif

/**
 * Billboarded nametag badges snap using the clip matrix captured during world text measurement.
 * TAB badges already start at the integer coordinates of the HUD text. Deferred GUI text
 * preparation measures only the GUI scale, leaving the cached clip matrix from a world draw.
 * Applying that matrix to a TAB glyph would move it as the camera moves.
 *
 * <p>On 1.21.4+, the public entry is {@code renderChar}, which reads the glyph instance's x/y and
 * then calls the (private) {@code render} overload with those values. The hook on {@code render}
 * is therefore on the path. A chain-friendly {@code @WrapOperation} on {@code renderChar}'s x()/y()
 * calls covers a future inlined renderChar. 1.13–1.14 use the older {@code render(TextureManager, …)}
 * signature and the same x/y modification.
 */
//#if MC >= 1.21.9
@Mixin(BakedSheetGlyph.class)
//#else
@Mixin(BakedGlyph.class)
//#endif
abstract class BadgeSnapMixin {
	/** Render-thread only: text is prepared and drawn on the client thread. */
	@Unique private static final float[] zr$snap = new float[2];
	@Unique private static float zr$snappedY;
	@Unique private static boolean zr$didSnap;

	@ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	//#if MC >= 1.15
	private float zr$snapX(float x, boolean italic, float x0, float y) {
	//#else
	private float zr$snapX(float x, net.minecraft.client.renderer.texture.TextureManager textures,
			boolean italic, float x0, float y) {
	//#endif
		zr$didSnap = false;
		if (!BadgeTexture.isNametagBadge(this)) {
			return x;
		}
		if (!TextDrawScale.snapOrigin(x, y, zr$snap)) {
			return x;
		}
		zr$didSnap = true;
		zr$snappedY = zr$snap[1];
		return zr$snap[0];
	}

	@ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float zr$snapY(float y) {
		return zr$didSnap ? zr$snappedY : y;
	}

	//#if MC >= 1.21.4
	//#if MC >= 1.21.9
	@WrapOperation(method = "renderChar", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/font/glyphs/BakedSheetGlyph$GlyphInstance;x()F"))
	//#else
	@WrapOperation(method = "renderChar", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/font/glyphs/BakedGlyph$GlyphInstance;x()F"))
	//#endif
	private float zr$charX(@Coerce Object inst, Operation<Float> original) {
		float x = original.call(inst);
		if (!BadgeTexture.isNametagBadge(this)) {
			return x;
		}
		float y = ((BadgeGlyphInstanceAccess) inst).zr$y();
		return TextDrawScale.snapOrigin(x, y, zr$snap) ? zr$snap[0] : x;
	}

	//#if MC >= 1.21.9
	@WrapOperation(method = "renderChar", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/font/glyphs/BakedSheetGlyph$GlyphInstance;y()F"))
	//#else
	@WrapOperation(method = "renderChar", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/font/glyphs/BakedGlyph$GlyphInstance;y()F"))
	//#endif
	private float zr$charY(@Coerce Object inst, Operation<Float> original) {
		float y = original.call(inst);
		if (!BadgeTexture.isNametagBadge(this)) {
			return y;
		}
		float x = ((BadgeGlyphInstanceAccess) inst).zr$x();
		return TextDrawScale.snapOrigin(x, y, zr$snap) ? zr$snap[1] : y;
	}
	//#endif
}
//#endif
