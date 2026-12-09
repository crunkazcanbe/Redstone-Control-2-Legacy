package cd4017be.rs_ctr2.math;


import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos;
public class MCConv {

	public static float[] blockRelVecF(Vec3d vec, BlockPos pos) {
		return new float[] {
			(float)(vec.x - pos.getX()),
			(float)(vec.y - pos.getY()),
			(float)(vec.z - pos.getZ())
		};
	}

	public static float[] dirVecF(EnumFacing dir, float l) {
		return new float[] {
			dir.getFrontOffsetX() * l,
			dir.getFrontOffsetY() * l,
			dir.getFrontOffsetZ() * l
		};
	}

	public static float[] intBitsToVec(int n, float[] out, int j, int[] rawIn, int i) {
		for (; n > 0; n--, j++, i++)
			out[j] = Float.intBitsToFloat(rawIn[i]);
		return out;
	}

	public static void vecToIntBits(int n, float[] in, int[] rawOut, int i) {
		for (int j = 0; j < n; j++, i++)
			rawOut[i] = Float.floatToRawIntBits(in[j]);
	}

}
