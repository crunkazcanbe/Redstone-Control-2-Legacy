package cd4017be.rs_ctr2.lib.compat;

/**Row-major 3x3 rotation matrix (MC 1.16 Matrix3f subset). */
public final class Matrix3f {

	public final float[] m = new float[9];

	public Matrix3f() {
		m[0] = m[4] = m[8] = 1F;
	}

	public Matrix3f(Matrix4f o) {
		for (int r = 0; r < 3; r++)
			for (int c = 0; c < 3; c++)
				m[r*3+c] = o.m[r*4+c];
	}

	public Matrix3f(Matrix3f o) {
		System.arraycopy(o.m, 0, m, 0, 9);
	}

	public Matrix3f copy() {
		return new Matrix3f(this);
	}

	public void mul(Matrix3f o) {
		float[] a = m.clone(), b = o.m;
		for (int r = 0; r < 3; r++)
			for (int c = 0; c < 3; c++)
				m[r*3+c] = a[r*3]*b[c] + a[r*3+1]*b[3+c] + a[r*3+2]*b[6+c];
	}

	public void mul(Quaternion q) {
		mul(new Matrix3f(q.toMatrix()));
	}

	public float tx(float x, float y, float z) { return m[0]*x + m[1]*y + m[2]*z; }
	public float ty(float x, float y, float z) { return m[3]*x + m[4]*y + m[5]*z; }
	public float tz(float x, float y, float z) { return m[6]*x + m[7]*y + m[8]*z; }

}
