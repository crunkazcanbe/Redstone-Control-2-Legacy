package cd4017be.rs_ctr2.lib.compat;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;

/**1.16 IVertexBuilder stand-in on top of a 1.12 BufferBuilder.
 * Collects the attributes of one vertex and emits them in the order of the target format. */
public final class IVertexBuilder {

	final RenderType type;
	final BufferBuilder buf;
	private final VertexFormat fmt;
	private double x, y, z;
	private float r = 1, g = 1, b = 1, a = 1, u, v, nx, ny = 1, nz;
	private int light = 0xf000f0;

	IVertexBuilder(RenderType type, BufferBuilder buf) {
		this.type = type;
		this.buf = buf;
		this.fmt = type.format;
	}

	public IVertexBuilder vertex(Matrix4f m, float x, float y, float z) {
		this.x = m.tx(x, y, z);
		this.y = m.ty(x, y, z);
		this.z = m.tz(x, y, z);
		return this;
	}

	public IVertexBuilder vertex(double x, double y, double z) {
		this.x = x; this.y = y; this.z = z;
		return this;
	}

	public IVertexBuilder color(float r, float g, float b, float a) {
		this.r = r; this.g = g; this.b = b; this.a = a;
		return this;
	}

	public IVertexBuilder color(int r, int g, int b, int a) {
		return color(r / 255F, g / 255F, b / 255F, a / 255F);
	}

	public IVertexBuilder uv(float u, float v) {
		this.u = u; this.v = v;
		return this;
	}

	public IVertexBuilder overlayCoords(int o) { return this; }
	public IVertexBuilder overlayCoords(int a, int b) { return this; }

	public IVertexBuilder uv2(int light) {
		this.light = light;
		return this;
	}

	public IVertexBuilder normal(float x, float y, float z) {
		nx = x; ny = y; nz = z;
		return this;
	}

	public IVertexBuilder normal(Matrix3f m, float x, float y, float z) {
		return normal(m.tx(x, y, z), m.ty(x, y, z), m.tz(x, y, z));
	}

	public void endVertex() {
		for (VertexFormatElement e : fmt.getElements())
			switch(e.getUsage()) {
			case POSITION: buf.pos(x, y, z); break;
			case COLOR: buf.color(r, g, b, a); break;
			case UV:
				if (e.getIndex() == 0) buf.tex(u, v);
				else buf.lightmap(light >> 16 & 0xffff, light & 0xffff);
				break;
			case NORMAL: buf.normal(nx, ny, nz); break;
			default:
			}
		buf.endVertex();
	}

	/**Draw a baked quad (1.12 ITEM/BLOCK vertex format, 7 ints per vertex)
	 * transformed by the given pose, tinted and lit. */
	public void addVertexData(MatrixStack.Entry e, BakedQuad quad, float r, float g, float b, float a, int light, int overlay) {
		int[] d = quad.getVertexData();
		int stride = quad.getFormat().getIntegerSize();
		Matrix4f m = e.pose();
		for (int i = 0; i < 4; i++) {
			int k = i * stride;
			float px = Float.intBitsToFloat(d[k]), py = Float.intBitsToFloat(d[k+1]), pz = Float.intBitsToFloat(d[k+2]);
			int c = d[k+3];
			float cr = (c & 0xff) / 255F, cg = (c >> 8 & 0xff) / 255F, cb = (c >> 16 & 0xff) / 255F;
			vertex(m, px, py, pz)
			.color(cr * r, cg * g, cb * b, a)
			.uv(Float.intBitsToFloat(d[k+4]), Float.intBitsToFloat(d[k+5]))
			.uv2(light).endVertex();
		}
	}

}
