package cd4017be.rs_ctr2.lib.compat;

public final class Vector3f {

	public static final Vector3f XP = new Vector3f(1, 0, 0), YP = new Vector3f(0, 1, 0), ZP = new Vector3f(0, 0, 1);
	public static final Vector3f XN = new Vector3f(-1, 0, 0), YN = new Vector3f(0, -1, 0), ZN = new Vector3f(0, 0, -1);

	private float x, y, z;

	public Vector3f() {}

	public Vector3f(float x, float y, float z) {
		this.x = x; this.y = y; this.z = z;
	}

	public float x() { return x; }
	public float y() { return y; }
	public float z() { return z; }

	public void set(float x, float y, float z) {
		this.x = x; this.y = y; this.z = z;
	}

	public void sub(Vector3f o) { x -= o.x; y -= o.y; z -= o.z; }
	public void add(Vector3f o) { x += o.x; y += o.y; z += o.z; }
	public void add(float a, float b, float c) { x += a; y += b; z += c; }
	public void mul(float f) { x *= f; y *= f; z *= f; }

	public void cross(Vector3f o) {
		float a = y * o.z - z * o.y, b = z * o.x - x * o.z, c = x * o.y - y * o.x;
		x = a; y = b; z = c;
	}

	public float dot(Vector3f o) { return x * o.x + y * o.y + z * o.z; }

	public boolean normalize() {
		float l = x*x + y*y + z*z;
		if (l < 1e-20F) return false;
		float f = (float)(1.0 / Math.sqrt(l));
		x *= f; y *= f; z *= f;
		return true;
	}

	public void transform(Matrix3f m) {
		float a = m.tx(x, y, z), b = m.ty(x, y, z), c = m.tz(x, y, z);
		x = a; y = b; z = c;
	}

	public Vector3f copy() { return new Vector3f(x, y, z); }

	public Quaternion rotationDegrees(float deg) {
		return new Quaternion(this, deg, true);
	}

	public Quaternion rotation(float rad) {
		return new Quaternion(this, rad, false);
	}

}
