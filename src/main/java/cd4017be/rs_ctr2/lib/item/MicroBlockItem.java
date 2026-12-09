package cd4017be.rs_ctr2.lib.item;

import static cd4017be.rs_ctr2.api.grid.GridPart.L_OUTER;

import java.util.ArrayList;

import cd4017be.rs_ctr2.api.grid.GridPart;
import cd4017be.rs_ctr2.api.grid.IGridHost;
import cd4017be.rs_ctr2.lib.part.MicroBlock;
import cd4017be.rs_ctr2.lib.render.MicroBlockFace;
import cd4017be.rs_ctr2.lib.render.model.IModelDataItem;
import cd4017be.rs_ctr2.lib.render.model.JitBakedModel;
import cd4017be.rs_ctr2.lib.render.model.ModelData;
import cd4017be.rs_ctr2.lib.text.TooltipUtil;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**4x4x4 bit of any full block, cut in the Microblock Workbench.
 * NBT: the wrapped block item stack + "state" (block state id).
 * @author CD4017BE (1.12 port) */
public class MicroBlockItem extends GridItem implements IModelDataItem {

	public MicroBlockItem(Properties p) {
		super(p);
	}

	@Override
	public GridPart createPart() {
		return new MicroBlock();
	}

	private ItemStack of(Block block) {
		return wrap(new ItemStack(block), block.getDefaultState(), 1);
	}

	@Override
	public void getSubItems(CreativeTabs group, NonNullList<ItemStack> items) {
		if (this.isInCreativeTab(group)) {
			items.add(of(Blocks.STONE));
			items.add(of(Blocks.PLANKS));
			items.add(of(Blocks.REDSTONE_BLOCK));
		}
	}

	@Override
	public String getItemStackDisplayName(ItemStack stack) {
		ItemStack cont = new ItemStack(stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound());
		return TooltipUtil.format(getDescriptionId(), cont.isEmpty() ? "?" : cont.getDisplayName());
	}

	@Override
	public EnumActionResult onInteract(
		IGridHost grid, ItemStack stack, EntityPlayer player,
		EnumHand hand, RayTraceResult hit
	) {
		if (hand == null) return EnumActionResult.PASS;
		int pos = IGridHost.target(hit, false);
		if (pos < 0 || grid.getPart(pos, L_OUTER) != null)
			pos = IGridHost.target(hit, true);
		if (pos < 0) return EnumActionResult.PASS;
		if (player.world.isRemote) return EnumActionResult.SUCCESS;
		NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
		IBlockState block = getBlock(tag);
		if (block == null) return EnumActionResult.FAIL;
		MicroBlock part = (MicroBlock)grid.findPart(
			p -> p instanceof MicroBlock && ((MicroBlock)p).block == block
		);
		final int p = pos;
		if (!(
			part != null ? part.addVoxel(p)
			: grid.addPart(new MicroBlock(block, tag, 1L << p))
		)) return EnumActionResult.FAIL;
		if (!player.isCreative()) stack.shrink(1);
		return EnumActionResult.SUCCESS;
	}

	/**@param stack a full block item
	 * @return 64 microblocks of it or empty if not a full cube */
	public ItemStack convert(ItemStack stack, World world, EntityPlayer player, BlockPos pos) {
		IBlockState state = getBlock(stack, world, player);
		return state != null ? wrap(stack, state, 64) : ItemStack.EMPTY;
	}

	@SuppressWarnings("deprecation")
	public static IBlockState getBlock(ItemStack stack, World world, EntityPlayer player) {
		if (!(stack.getItem() instanceof ItemBlock)) return null;
		Block block = ((ItemBlock)stack.getItem()).getBlock();
		IBlockState state;
		try {
			state = block.getStateFromMeta(stack.getItem().getMetadata(stack.getMetadata()));
		} catch (RuntimeException e) {
			return null;
		}
		return state.isFullCube() && state.isOpaqueCube() || state.isFullCube() && block.getRegistryName().getResourcePath().contains("glass") ? state : null;
	}

	/**@return block state stored in the microblock item nbt */
	@SuppressWarnings("deprecation")
	public static IBlockState getBlock(NBTTagCompound tag) {
		if (!tag.hasKey("state")) return null;
		IBlockState state = Block.getStateById(tag.getInteger("state"));
		return state.getBlock() == Blocks.AIR ? null : state;
	}

	public ItemStack wrap(ItemStack stack, IBlockState state, int n) {
		ItemStack ret = new ItemStack(this, n);
		NBTTagCompound nbt = new NBTTagCompound();
		stack.writeToNBT(nbt);
		nbt.setByte("Count", (byte)1);
		nbt.setInteger("state", Block.getStateId(state));
		ret.setTagCompound(nbt);
		return ret;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public ModelData getModelData(ItemStack stack, World world, EntityLivingBase entity) {
		IBlockState state = getBlock(stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound());
		if (state == null) //so the item is not invisible in recipes
			state = Blocks.STONE.getDefaultState();
		ModelData data = new ModelData();
		ArrayList<BakedQuad> quads = JitBakedModel.make(data).inner();
		float[] ofs = {.25F, .25F, .25F}, size = {.5F, .5F, .5F};
		for (MicroBlockFace f : MicroBlockFace.facesOf(state))
			if (f != null) quads.add(f.makeRect(ofs, size));
		return data;
	}

}
