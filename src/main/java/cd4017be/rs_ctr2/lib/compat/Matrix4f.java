package cd4017be.rs_ctr2.lib.compat;

import java.nio.FloatBuffer;

/**Row-major 4x4 matrix with the subset of the MC 1.16 Matrix4f API used by this mod.
 * (1.12 has no CPU-side matrix stack, so the 1.16 render code runs on this.) */
public final class Matrix4f {

	/** m[row*4 + col] */
	public final float[] m = new float[16];

	public Matrix4f() {}

	/**@param rowMajor 16 values, row major (same as 1.16 Matrix4f(float[])) */
	public Matrix4f(float[] rowMajor) {
		System.arraycopy(rowMajor, 0, m, 0, 16);
	}

	public Matrix4f(Matrix4f o) {
		System.arraycopy(o.m, 0, m, 0, 16);
	}

	public Matrix4f(Quaternion q) {
		setIdentity();
		multiply(q);
	}

	public Matrix4f copy() {
		return new Matrix4f(this);
	}

	public void setIdentity() {
		java.util.Arrays.fill(m, 0F);
		m[0] = m[5] = m[10] = m[15] = 1F;
	}

	/** this = this * o */
	public void multiply(Matrix4f o) {
		float[] a = m.clone(), b = o.m;
		for (int r = 0; r < 4; r++)
			for (int c = 0; c < 4; c++)
				m[r*4+c] = a[r*4]*b[c] + a[r*4+1]*b[4+c] + a[r*4+2]*b[8+c] + a[r*4+3]*b[12+c];
	}

	public void multiply(Quaternion q) {
		multiply(q.toMatrix());
	}

	public void multiply(float f) {
		for (int i = 0; i < 16; i++) m[i] *= f;
	}

	public void translate(float x, float y, float z) {
		m[3] += m[0]*x + m[1]*y + m[2]*z;
		m[7] += m[4]*x + m[5]*y + m[6]*z;
		m[11] += m[8]*x + m[9]*y + m[10]*z;
		m[15] += m[12]*x + m[13]*y + m[14]*z;
	}

	public static Matrix4f createTranslateMatrix(float x, float y, float z) {
		Matrix4f r = new Matrix4f();
		r.setIdentity();
		r.m[3] = x; r.m[7] = y; r.m[11] = z;
		return r;
	}

	public void setTranslation(float x, float y, float z) {
		setIdentity();
		m[3] = x; m[7] = y; m[11] = z;
	}

	public static Matrix4f createScaleMatrix(float x, float y, float z) {
		Matrix4f r = new Matrix4f();
		r.m[0] = x; r.m[5] = y; r.m[10] = z; r.m[15] = 1F;
		return r;
	}

	public float tx(float x, float y, float z) { return m[0]*x + m[1]*y + m[2]*z + m[3]; }
	public float ty(float x, float y, float z) { return m[4]*x + m[5]*y + m[6]*z + m[7]; }
	public float tz(float x, float y, float z) { return m[8]*x + m[9]*y + m[10]*z + m[11]; }

	/** column major for glMultMatrix */
	public void store(FloatBuffer fb) {
		for (int c = 0; c < 4; c++)
			for (int r = 0; r < 4; r++)
				fb.put(m[r*4+c]);
	}

}
