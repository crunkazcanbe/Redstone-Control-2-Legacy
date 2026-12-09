package cd4017be.rs_ctr2.lib.compat;

public final class Vector4f {

	private float x, y, z, w;

	public Vector4f() {}

	public Vector4f(float x, float y, float z, float w) {
		this.x = x; this.y = y; this.z = z; this.w = w;
	}

	public float x() { return x; }
	public float y() { return y; }
	public float z() { return z; }
	public float w() { return w; }

	public void set(float x, float y, float z, float w) {
		this.x = x; this.y = y; this.z = z; this.w = w;
	}

	public void transform(Matrix4f m) {
		float[] a = m.m;
		float nx = a[0]*x + a[1]*y + a[2]*z + a[3]*w;
		float ny = a[4]*x + a[5]*y + a[6]*z + a[7]*w;
		float nz = a[8]*x + a[9]*y + a[10]*z + a[11]*w;
		float nw = a[12]*x + a[13]*y + a[14]*z + a[15]*w;
		x = nx; y = ny; z = nz; w = nw;
	}

	public void perspectiveDivide() {
		x /= w; y /= w; z /= w; w = 1F;
	}

}
