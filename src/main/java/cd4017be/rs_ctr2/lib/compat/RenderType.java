package cd4017be.rs_ctr2.lib.compat;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;

/**Stand-in for the 1.16 RenderType: just picks a vertex format + draw mode + blending. */
public final class RenderType {

	private static final RenderType
	SOLID = new RenderType("solid", DefaultVertexFormats.BLOCK, GL11.GL_QUADS, false, true),
	CUTOUT = new RenderType("cutout", DefaultVertexFormats.BLOCK, GL11.GL_QUADS, false, true),
	TRANSLUCENT = new RenderType("translucent", DefaultVertexFormats.BLOCK, GL11.GL_QUADS, true, true),
	LINES = new RenderType("lines", DefaultVertexFormats.POSITION_COLOR, GL11.GL_LINES, true, false);

	public final String name;
	public final VertexFormat format;
	public final int mode;
	public final boolean blend, textured;
	final int order;
	private static int n;

	private RenderType(String name, VertexFormat format, int mode, boolean blend, boolean textured) {
		this.name = name;
		this.format = format;
		this.mode = mode;
		this.blend = blend;
		this.textured = textured;
		this.order = n++;
	}

	public static RenderType solid() { return SOLID; }
	public static RenderType cutout() { return CUTOUT; }
	public static RenderType cutoutMipped() { return CUTOUT; }
	public static RenderType translucent() { return TRANSLUCENT; }
	public static RenderType lines() { return LINES; }

}
