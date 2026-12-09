package cd4017be.rs_ctr2.lib.util;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.math.AxisAlignedBB;

/**4x4x4 voxel grid (bit packed long) -> list of boxes (1.12 has no VoxelShape).
 * Merges voxels into rows along X then extends them along Z where possible.
 * @author CD4017BE (1.12 port) */
public final class VoxelShape4x4x4 {

	public static List<AxisAlignedBB> boxes(long grid) {
		ArrayList<AxisAlignedBB> list = new ArrayList<>();
		long g = grid;
		while (g != 0) {
			int i = Long.numberOfTrailingZeros(g);
			int x0 = i & 3, y = i >> 2 & 3, z0 = i >> 4 & 3;
			int x1 = x0;
			while (x1 < 3 && (g >>> (x1 + 1 | y << 2 | z0 << 4) & 1) != 0) x1++;
			long row = 0;
			for (int x = x0; x <= x1; x++) row |= 1L << (x | y << 2);
			int z1 = z0;
			while (z1 < 3 && (g >>> ((z1 + 1) << 4) & row) == row) z1++;
			for (int z = z0; z <= z1; z++) g &= ~(row << (z << 4));
			list.add(new AxisAlignedBB(x0 * .25, y * .25, z0 * .25, (x1 + 1) * .25, (y + 1) * .25, (z1 + 1) * .25));
		}
		return list;
	}

}
