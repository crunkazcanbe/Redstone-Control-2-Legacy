package cd4017be.rs_ctr2.lib.part;


import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import static cd4017be.rs_ctr2.lib.network.Sync.ALL;
import static cd4017be.rs_ctr2.lib.network.Sync.Type.Enum;

import cd4017be.rs_ctr2.lib.compat.MatrixStack;

import cd4017be.rs_ctr2.api.grid.GridPart;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.render.GridModels;
import cd4017be.rs_ctr2.lib.render.model.JitBakedModel;
import cd4017be.rs_ctr2.lib.util.Orientation;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * @author CD4017BE */
public abstract class OrientedPart extends GridPart {

	@Sync(to=ALL, type=Enum)
	public Orientation orient;
	@Sync(to=ALL)
	public byte pos;

	public OrientedPart(int ports) {
		super(ports);
	}

	public void set(int pos, Orientation orient) {
		this.pos = (byte)pos;
		this.orient = orient;
	}

	protected void setPort(int i, int pos, EnumFacing dir, int type) {
		ports[i] = port(orient, pos, dir, type);
	}

	protected void setBounds(int p0, int p1) {
		bounds = bounds(pos(p0, orient), pos(p1, orient));
	}

	public static short port(Orientation orient, int pos, EnumFacing dir, int type) {
		return port(pos(pos, orient), orient.apply(dir), type);
	}

	public static int pos(int pos, Orientation orient) {
		int o = orient.o;
		pos ^= (o & 1 | o >> 2 & 4 | o >> 4 & 16) * 3;
		return (pos & 3) << (o & 6)
		| (pos >> 2 & 3) << (o >> 4 & 6)
		| (pos >> 4 & 3) << (o >> 8 & 6);
	}

	/**@return whether the part touches the front adjacent block */
	protected boolean onEdge() {
		return (bounds & FACES[orient.b.ordinal()^1]) != 0;
	}

	@Override
	public void loadState(NBTTagCompound nbt, int mode) {
		super.loadState(nbt, mode);
		set(pos, orient);
	}

	@SideOnly(Side.CLIENT)
	protected ResourceLocation model() {
		return new ModelResourceLocation(item().getRegistryName(), "inventory");
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void fillModel(JitBakedModel model, long opaque) {
		GridModels.putCube(model(), model, bounds, opaque, pos, orient.o);
	}

	@SideOnly(Side.CLIENT)
	protected void transform(MatrixStack ms, float r, float u, float b) {
		ms.last().pose().multiply(orient.mat4);
		ms.last().normal().mul(orient.mat3);
		ms.translate((pos & 3) * .25F + r, (pos >> 2 & 3) * .25F + u, (pos >> 4 & 3) * .25F + b);
	}

	@SideOnly(Side.CLIENT)
	protected void transform(MatrixStack ms) {
		transform(ms, 0, 0, 0);
	}

	@Override
	public boolean canRotate() {
		return true;
	}

	@Override
	public void rotate(int steps) {
		Orientation o;
		switch(steps & 3) {
		case 1: o = Orientation.W12; break;
		case 2: o = Orientation.N12; break;
		case 3: o = Orientation.E12; break;
		default: return;
		}
		set(pos, o.apply(orient));
	}

	@Override
	public boolean canMove(EnumFacing d, int n) {
		long m = mask(d.ordinal(), n);
		return (bounds & m) == 0 || (bounds & ~m) == 0;
	}

	@Override
	public GridPart move(EnumFacing d, int n) {
		d = orient.inv().apply(d);
		int x = (pos      & 3) + d.getFrontOffsetX() * n;
		int y = (pos >> 2 & 3) + d.getFrontOffsetY() * n;
		int z = (pos >> 4 & 3) + d.getFrontOffsetZ() * n;
		set(x & 3 | (y & 3) << 2 | (z & 3) << 4 | pos & 0xc0, orient);
		return ((x | y | z) & -4) == 0 ? null : this;
	}

}
