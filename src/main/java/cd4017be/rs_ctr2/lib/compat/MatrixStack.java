package cd4017be.rs_ctr2.lib.compat;

import java.nio.FloatBuffer;
import java.util.ArrayDeque;

import org.lwjgl.BufferUtils;

import net.minecraft.client.renderer.GlStateManager;

/**CPU side matrix stack (MC 1.16 MatrixStack subset) for the ported 1.16 render code.
 * Vertices are transformed on the CPU via {@link IVertexBuilder}; immediate-mode
 * 1.12 drawing (fonts, items) uses {@link #glPush()}/{@link #glPop()}. */
public final class MatrixStack {

	private final ArrayDeque<Entry> stack = new ArrayDeque<>();

	public MatrixStack() {
		Matrix4f m = new Matrix4f();
		m.setIdentity();
		stack.add(new Entry(m, new Matrix3f()));
	}

	public void pushPose() {
		Entry e = stack.getLast();
		stack.addLast(new Entry(e.pose.copy(), e.normal.copy()));
	}

	public void popPose() {
		stack.removeLast();
	}

	public Entry last() {
		return stack.getLast();
	}

	public boolean clear() {
		return stack.size() == 1;
	}

	public void translate(double x, double y, double z) {
		stack.getLast().pose.translate((float)x, (float)y, (float)z);
	}

	public void scale(float x, float y, float z) {
		Entry e = stack.getLast();
		e.pose.multiply(Matrix4f.createScaleMatrix(x, y, z));
		if (x == y && y == z) {
			if (x < 0) e.normal.mul(new Matrix3f(Matrix4f.createScaleMatrix(-1, -1, -1)));
			return;
		}
		float ix = 1F / x, iy = 1F / y, iz = 1F / z;
		float f = (float)(1.0 / Math.cbrt(ix * iy * iz));
		e.normal.mul(new Matrix3f(Matrix4f.createScaleMatrix(f * ix, f * iy, f * iz)));
	}

	public void mulPose(Quaternion q) {
		Entry e = stack.getLast();
		e.pose.multiply(q);
		e.normal.mul(q);
	}

	private static final FloatBuffer FB = BufferUtils.createFloatBuffer(16);

	/** push the current pose onto the GL matrix stack (for 1.12 immediate drawing) */
	public void glPush() {
		glPush(last().pose);
	}

	public static void glPush(Matrix4f m) {
		GlStateManager.pushMatrix();
		FB.clear();
		m.store(FB);
		FB.flip();
		GlStateManager.multMatrix(FB);
	}

	public static void glPop() {
		GlStateManager.popMatrix();
	}

	public static final class Entry {
		final Matrix4f pose;
		final Matrix3f normal;

		Entry(Matrix4f pose, Matrix3f normal) {
			this.pose = pose;
			this.normal = normal;
		}

		public Matrix4f pose() { return pose; }
		public Matrix3f normal() { return normal; }
	}

}
