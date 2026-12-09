package cd4017be.rs_ctr2.lib.compat;

/**MC 1.16 Quaternion subset. */
public final class Quaternion {

	public float i, j, k, r;

	public Quaternion(float i, float j, float k, float r) {
		this.i = i; this.j = j; this.k = k; this.r = r;
	}

	public Quaternion(Vector3f axis, float angle, boolean degrees) {
		if (degrees) angle *= (float)Math.PI / 180F;
		float s = (float)Math.sin(angle / 2F);
		i = axis.x() * s; j = axis.y() * s; k = axis.z() * s;
		r = (float)Math.cos(angle / 2F);
	}

	/** Euler angles X then Y then Z (same as 1.16) */
	public Quaternion(float x, float y, float z, boolean degrees) {
		if (degrees) {
			x *= (float)Math.PI / 180F;
			y *= (float)Math.PI / 180F;
			z *= (float)Math.PI / 180F;
		}
		float sx = (float)Math.sin(0.5F * x), cx = (float)Math.cos(0.5F * x);
		float sy = (float)Math.sin(0.5F * y), cy = (float)Math.cos(0.5F * y);
		float sz = (float)Math.sin(0.5F * z), cz = (float)Math.cos(0.5F * z);
		i = sx * cy * cz + cx * sy * sz;
		j = cx * sy * cz - sx * cy * sz;
		k = sx * sy * cz + cx * cy * sz;
		r = cx * cy * cz - sx * sy * sz;
	}

	public Quaternion(Quaternion q) {
		this(q.i, q.j, q.k, q.r);
	}

	public void mul(Quaternion q) {
		float a = r * q.i + i * q.r + j * q.k - k * q.j;
		float b = r * q.j - i * q.k + j * q.r + k * q.i;
		float c = r * q.k + i * q.j - j * q.i + k * q.r;
		float d = r * q.r - i * q.i - j * q.j - k * q.k;
		i = a; j = b; k = c; r = d;
	}

	public Matrix4f toMatrix() {
		float ii = 2F * i * i, jj = 2F * j * j, kk = 2F * k * k;
		float ij = i * j, jk = j * k, ki = k * i, ir = i * r, jr = j * r, kr = k * r;
		return new Matrix4f(new float[] {
			1F - jj - kk, 2F * (ij - kr), 2F * (ki + jr), 0,
			2F * (ij + kr), 1F - ii - kk, 2F * (jk - ir), 0,
			2F * (ki - jr), 2F * (jk + ir), 1F - ii - jj, 0,
			0, 0, 0, 1
		});
	}

}
