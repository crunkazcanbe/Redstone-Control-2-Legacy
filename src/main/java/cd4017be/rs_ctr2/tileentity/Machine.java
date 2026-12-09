package cd4017be.rs_ctr2.tileentity;


import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagLongArray;
import static cd4017be.rs_ctr2.lib.network.Sync.SAVE;
import cd4017be.rs_ctr2.api.grid.ExtGridPorts;
import cd4017be.rs_ctr2.api.grid.IGridPortHolder;
import cd4017be.rs_ctr2.lib.tileentity.BaseTileEntity;
import cd4017be.rs_ctr2.lib.util.Orientation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants.NBT;

/**@author CD4017BE */
public abstract class Machine extends BaseTileEntity implements IGridPortHolder {

	protected final ExtGridPorts ports = new ExtGridPorts(this);

	public Machine() {
		super();
	}

	@Override
	public ExtGridPorts extPorts() {
		return ports;
	}

	@Override
	public void storeState(NBTTagCompound nbt, int mode) {
		super.storeState(nbt, mode);
		if ((mode & SAVE) != 0)
			nbt.setTag("ports", ports.serializeNBT());
	}

	@Override
	public void loadState(NBTTagCompound nbt, int mode) {
		super.loadState(nbt, mode);
		if ((mode & SAVE) != 0 && nbt.hasKey("ports", NBT.TAG_LONG_ARRAY))
			ports.deserializeNBT((NBTTagLongArray)nbt.getTag("ports"));
	}

	@Override
	public void updateContainingBlockInfo() {
		super.updateContainingBlockInfo();
		if (world.isRemote) return;
		ports.clear();
		init(ports, orientation());
	}

	protected abstract void init(ExtGridPorts ports, Orientation o);

	@Override
	public void onLoad() {
		if (!world.isRemote) ports.onLoad();
		super.onLoad();
	}

	@Override
	protected void onUnload() {
		super.onUnload();
		if (!world.isRemote) ports.onUnload();
	}

	@Override
	public void invalidate() {
		super.invalidate();
		if (!world.isRemote) ports.onRemove();
	}

	@Override
	public World world() {
		return world;
	}

	@Override
	public BlockPos pos() {
		return pos;
	}

}
