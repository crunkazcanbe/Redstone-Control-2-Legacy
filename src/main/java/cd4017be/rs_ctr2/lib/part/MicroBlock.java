package cd4017be.rs_ctr2.lib.part;


import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import static cd4017be.rs_ctr2.Content.microblock;
import cd4017be.rs_ctr2.api.grid.*;
import cd4017be.rs_ctr2.lib.item.MicroBlockItem;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.lib.render.MicroBlockFace;
import cd4017be.rs_ctr2.lib.render.model.JitBakedModel;
import cd4017be.rs_ctr2.lib.util.ItemFluidUtil;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import cd4017be.rs_ctr2.lib.util.EmptyWorld;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**@author CD4017BE */
public class MicroBlock extends GridPart {

	public IBlockState block;
	private NBTTagCompound tag;

	public MicroBlock() {
		super(0);
	}

	public MicroBlock(IBlockState block, NBTTagCompound tag, long bounds) {
		this();
		this.block = block;
		this.tag = tag;
		this.bounds = bounds;
	}

	@Override
	public void storeState(NBTTagCompound nbt, int mode) {
		super.storeState(nbt, mode);
		nbt.setLong("m", bounds);
		nbt.setInteger("s", Block.getStateId(block));
		if ((mode & Sync.SAVE) != 0)
			nbt.setTag("t", tag);
	}

	@Override
	public void loadState(NBTTagCompound nbt, int mode) {
		super.loadState(nbt, mode);
		bounds = nbt.getLong("m");
		block = Block.getStateById(nbt.getInteger("s"));
		tag = nbt.getCompoundTag("t");
	}

	@Override
	public Object getHandler(int port) {return null;}

	@Override
	public void setHandler(int port, Object handler) {}

	@Override
	public boolean isMaster(int channel) {
		return false;
	}

	@Override
	public MicroBlockItem item() {
		return microblock;
	}

	@SuppressWarnings("deprecation")
	@Override
	public ItemStack asItemStack() {
		ItemStack stack;
		if (!tag.hasNoTags()) {
			stack = super.asItemStack();
			stack.setTagCompound(tag);
		} else stack = item().wrap(
			new ItemStack(block.getBlock(), 1, block.getBlock().damageDropped(block)), block, 1
		);
		stack.setCount(Long.bitCount(bounds));
		return stack;
	}

	@Override
	public byte getLayer() {
		return L_OUTER;
	}

	@Override
	public long opaque() {
		return block.isOpaqueCube() ? bounds : 0;
	}

	@Override
	public EnumActionResult
	onInteract(EntityPlayer player, EnumHand hand, RayTraceResult hit, int pos) {
		if (hand != null) return EnumActionResult.PASS;
		if (!player.world.isRemote && player.getHeldItemMainhand().getItem() instanceof IGridItem) {
			long b = bounds & ~(1L << pos);
			if (b == 0) {
				IGridHost host = this.host;
				host.removePart(this);
				host.removeIfEmpty();
			} else setBounds(b);
			if (!player.isCreative()) {
				ItemStack stack = new ItemStack(item());
				stack.setTagCompound(tag);
				ItemFluidUtil.dropStack(stack, player);
			}
		}
		return EnumActionResult.SUCCESS;
	}

	public boolean addVoxel(int pos) {
		if (host.getPart(pos, L_OUTER) != null) return false;
		setBounds(bounds | 1L << pos);
		return true;
	}

	@Override
	public int analogOutput(EnumFacing side) {
		return block.getWeakPower(EmptyWorld.INSTANCE, BlockPos.ORIGIN, side);
	}

	@Override
	public boolean connectRedstone(EnumFacing side) {
		return block.getBlock().canConnectRedstone(block, EmptyWorld.INSTANCE, BlockPos.ORIGIN, side);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void fillModel(JitBakedModel model, long opaque) {
		MicroBlockFace.drawVoxels(model, block, bounds, opaque);
	}

	@Override
	public boolean merge(IGridHost host) {
		MicroBlock part = (MicroBlock)host.findPart(
			p -> p instanceof MicroBlock && ((MicroBlock)p).block == block
		);
		if (part == null) return true;
		part.bounds |= bounds;
		return false;
	}

	@Override
	public boolean canMove(EnumFacing d, int n) {
		return true;
	}

	@Override
	protected GridPart copy(long bounds) {
		return new MicroBlock(block, tag, bounds);
	}

	@Override
	public boolean canRotate() {
		return true;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void rotate(int steps) {
		block = block.withRotation(Rotation.values()[steps & 3]);
		super.rotate(steps);
	}

}
