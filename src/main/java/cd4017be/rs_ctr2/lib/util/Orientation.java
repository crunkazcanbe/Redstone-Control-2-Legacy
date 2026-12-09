package cd4017be.rs_ctr2.lib.util;

import static net.minecraft.util.EnumFacing.*;

import cd4017be.rs_ctr2.lib.compat.Matrix3f;
import cd4017be.rs_ctr2.lib.compat.Matrix4f;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.Vec3i;

/**
 * 
 * @author CD4017BE
 */
public enum Orientation implements IStringSerializable {
	S12(UP, SOUTH), S9(EAST, SOUTH), S6(DOWN, SOUTH), S3(WEST, SOUTH),
	W12(UP, WEST), W9(SOUTH, WEST), W6(DOWN, WEST), W3(NORTH, WEST),
	N12(UP, NORTH), N9(WEST, NORTH), N6(DOWN, NORTH), N3(EAST, NORTH),
	E12(UP, EAST), E9(NORTH, EAST), E6(DOWN, EAST), E3(SOUTH, EAST),
	UN(NORTH, UP), UE(EAST,  UP), US(SOUTH,  UP), UW(WEST, UP),
	DS(SOUTH,DOWN), DE(EAST, DOWN), DN(NORTH, DOWN), DW(WEST,DOWN);

	private static final Orientation[] VALUES = values(), INVERSE = {
		S12, S3, S6, S9,
		E12, UW, W6, DE,
		N12, N9, N6, N3,
		W12, DW, E6, UE,
		DS, E3, US, W9,
		UN, W3, DN, E9,
	};

	/** pointing right or along input X axis */
	public final EnumFacing r;
	/** pointing up or along input Y axis */
	public final EnumFacing u;
	/** pointing back or along input Z axis */
	public final EnumFacing b;
	/** {@link Orient} equivalent */
	public final int o;
	/** transformation matrix centered at (0.5, 0.5, 0.5) */
	public final Matrix4f mat4;
	/** rotation matrix */
	public final Matrix3f mat3;

	private Orientation(EnumFacing u, EnumFacing b) {
		this.u = u;
		this.b = b;
		Vec3i vec = u.getDirectionVec().crossProduct(b.getDirectionVec());
		this.r = EnumFacing.getFacingFromVector(vec.getX(), vec.getY(), vec.getZ());
		this.o = (r.getAxis().ordinal() << 1 | r.ordinal() & 1
		| u.getAxis().ordinal() << 5 | u.ordinal() << 4 & 0x10
		| b.getAxis().ordinal() << 9 | b.ordinal() << 8 & 0x100)
		^ 0x111;
		float [] m = {
			r.getFrontOffsetX(), u.getFrontOffsetX(), b.getFrontOffsetX(), -1,
			r.getFrontOffsetY(), u.getFrontOffsetY(), b.getFrontOffsetY(), -1,
			r.getFrontOffsetZ(), u.getFrontOffsetZ(), b.getFrontOffsetZ(), -1,
			           0,            0,            0, 1
		};
		for (int i = 0; i < 12; i+=4)
			m[i+3] = (m[i] + m[i+1] + m[i+2] + m[i+3]) * -0.5F;
		this.mat4 = new Matrix4f(m);
		this.mat3 = new Matrix3f(mat4);
	}

	public static Orientation byBack(EnumFacing b) {
		for (int i = 0; i < 24; i+=4) {
			Orientation o = VALUES[i];
			if (o.b == b) return o;
		}
		return null;
	}

	public static Orientation byBackUp(EnumFacing b, EnumFacing u) {
		for (int i = 0; i < 24; i+=4) {
			Orientation o = VALUES[i];
			if (o.b != b) continue;
			if (o.u == u) return o;
			if ((o = VALUES[i+1]).u == u) return o;
			if ((o = VALUES[i+2]).u == u) return o;
			if ((o = VALUES[i+3]).u == u) return o;
			return null;
		}
		return null;
	}

	public static Orientation byBackRight(EnumFacing b, EnumFacing r) {
		for (int i = 0; i < 24; i+=4) {
			Orientation o = VALUES[i];
			if (o.b != b) continue;
			if (o.r == r) return o;
			if ((o = VALUES[i+1]).r == r) return o;
			if ((o = VALUES[i+2]).r == r) return o;
			if ((o = VALUES[i+3]).r == r) return o;
			return null;
		}
		return null;
	}

	public static Orientation byIndex(int i) {
		return VALUES[(i &= 31) < 24 ? i : i-8];
	}

	/**@return orientation that reverses this one */
	public Orientation inv() {
		return INVERSE[ordinal()];
	}

	public Orientation apply(Orientation orient) {
		return byBackUp(apply(orient.b), apply(orient.u));
	}

	public EnumFacing apply(EnumFacing dir) {
		switch(dir) {
		case DOWN: return u.getOpposite();
		case UP: return u;
		case NORTH: return b.getOpposite();
		case SOUTH: return b;
		case WEST: return r.getOpposite();
		default: return r;
		}
	}

	@Override
	public String getName() {
		return name().toLowerCase();
	}

}
