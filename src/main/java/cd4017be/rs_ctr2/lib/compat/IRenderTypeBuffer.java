package cd4017be.rs_ctr2.lib.compat;

import java.util.ArrayList;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;

/**1.16 IRenderTypeBuffer stand-in: collects vertices per {@link RenderType} and draws
 * them all in {@link #endBatch()} with the current GL transformation. */
public class IRenderTypeBuffer {

	private final ArrayList<IVertexBuilder> buffers = new ArrayList<>();

	public IVertexBuilder getBuffer(RenderType type) {
		for (IVertexBuilder b : buffers)
			if (b.type == type) return b;
		IVertexBuilder b = new IVertexBuilder(type, new BufferBuilder(4096));
		b.buf.begin(type.mode, type.format);
		buffers.add(b);
		return b;
	}

	public boolean isEmpty() {
		return buffers.isEmpty();
	}

	/** draw everything that was collected (call with the GL matrix set to the origin used by the MatrixStack) */
	public void endBatch() {
		if (buffers.isEmpty()) return;
		buffers.sort((a, b) -> a.type.order - b.type.order);
		Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.shadeModel(Minecraft.isAmbientOcclusionEnabled() ? GL11.GL_SMOOTH : GL11.GL_FLAT);
		for (IVertexBuilder b : buffers) {
			RenderType t = b.type;
			if (t.blend) {
				GlStateManager.enableBlend();
				GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
			} else GlStateManager.disableBlend();
			if (t.textured) GlStateManager.enableTexture2D();
			else GlStateManager.disableTexture2D();
			b.buf.finishDrawing();
			draw(b.buf);
		}
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		RenderHelper.enableStandardItemLighting();
		buffers.clear();
	}

	private static void draw(BufferBuilder b) {
		if (b.getVertexCount() == 0) return;
		// borrow the vanilla tessellator's upload path
		net.minecraft.client.renderer.WorldVertexBufferUploader up = new net.minecraft.client.renderer.WorldVertexBufferUploader();
		up.draw(b);
	}

	@SuppressWarnings("unused")
	private static Tessellator tes() { return Tessellator.getInstance(); }

}
