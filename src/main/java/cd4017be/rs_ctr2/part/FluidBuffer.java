package cd4017be.rs_ctr2.part;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentTranslation;
import static cd4017be.rs_ctr2.Content.fluid_buffer;
import static cd4017be.rs_ctr2.Content.fluid_cable;
import static cd4017be.rs_ctr2.Main.SERVER_CFG;
import java.util.function.*;

import org.apache.commons.lang3.ArrayUtils;

import cd4017be.rs_ctr2.api.grid.IGridHost;
import cd4017be.rs_ctr2.api.grid.IGridItem;
import cd4017be.rs_ctr2.api.grid.port.IFluidAccess;
import cd4017be.rs_ctr2.lib.network.Sync;
import cd4017be.rs_ctr2.Main;
import cd4017be.rs_ctr2.util.Utils;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.fluids.capability.FluidTankProperties;
import cd4017be.rs_ctr2.lib.util.FluidCompat;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;


/**
 * @author CD4017BE */
public class FluidBuffer extends MultiBlock<FluidBuffer>
implements IFluidAccess, IFluidHandler {

	@Sync public FluidStack content = null;
	int max;

	public FluidBuffer(int pos) {
		super(pos);
	}

	@Override
	public Item item() {
		return fluid_buffer;
	}

	@Override
	public Object getHandler(int port) {
		return this;
	}

	@Override
	public void setHandler(int port, Object handler) {}

	@Override
	public boolean isMaster(int port) {
		return false;
	}

	@Override
	public void getContent(ObjIntConsumer<FluidStack> inspector, int rec) {
		inspector.accept(content, max);
	}

	@Override
	public int transfer(
		int amount, Predicate<FluidStack> filter, ToIntFunction<FluidStack> target, int rec
	) {
		int n = FluidCompat.amount(content);
		amount = Math.min(amount, n);
		if (amount <= 0 || !filter.test(content)) return 0;
		content.amount = amount;
		amount = target.applyAsInt(content);
		content = FluidCompat.withAmount(content, n - amount);
		return amount;
	}

	@Override
	public int insert(FluidStack stack, int rec) {
		if (stack == null) return 0;
		int n = FluidCompat.amount(content);
		int m = Math.min(max - n, stack.amount);
		if (m <= 0) return 0;
		if (n == 0) content = new FluidStack(stack, m);
		else if (content.isFluidEqual(stack)) content.amount += m;
		else return 0;
		return m;
	}

	@Override
	public FluidBuffer setHost(IGridHost host) {
		super.setHost(host);
		if (host == null) return this;
		if (FluidCompat.amount(content) > max)
			content = FluidCompat.withAmount(content, max);
		return this;
	}

	@Override
	protected void onBoundsChange() {
		int n = Long.bitCount(bounds);
		max = n * SERVER_CFG.fluid_buffer_size.get();
		setHost(host);
	}

	@Override
	protected EnumActionResult createPort(IGridItem item, short port, boolean client) {
		if (item != fluid_cable) return EnumActionResult.PASS;
		if (client) return EnumActionResult.SUCCESS;
		IGridHost host = this.host;
		host.removePart(this);
		ports = ArrayUtils.add(ports, (short)(port | TYPE_ID << 12));
		host.addPart(this);
		return EnumActionResult.SUCCESS;
	}

	@Override
	protected EnumActionResult onInteract(EntityPlayer player, boolean client) {
		ItemStack stack = player.getHeldItemMainhand();
		return Utils.serverAction(client, stack.isEmpty() ? ()-> {
			player.sendStatusMessage(new TextComponentTranslation(
				"msg.rs_ctr2.fluid_buffer",
				FluidCompat.amount(content), max,
				FluidCompat.name(content),
				Long.bitCount(bounds)
			), true);
		} : ()-> FluidUtil.interactWithFluidHandler(player, EnumHand.MAIN_HAND, this));
	}

	@Override
	protected FluidBuffer splitOff(long splitBounds, long thisBounds) {
		FluidBuffer other = new FluidBuffer(-1);
		if (!FluidCompat.isEmpty(content)) {
			int n = (int)((long)content.amount
				* (long)Long.bitCount(splitBounds)
				/ (long)Long.bitCount(thisBounds)
			);
			other.content = FluidCompat.withAmount(content.copy(), n);
			content = FluidCompat.withAmount(content, content.amount - n);
		}
		return other;
	}

	@Override
	public FluidBuffer findAdjacent(IGridHost host, long b) {
		long o = outline(b) & ~b;
		FluidStack stack = content;
		return (FluidBuffer)host.findPart(FluidCompat.isEmpty(stack)
			? p -> (p.bounds & o) != 0 && p instanceof FluidBuffer
			: p -> {
				if (!((p.bounds & o) != 0 && p instanceof FluidBuffer))
					return false;
				FluidStack stack1 = ((FluidBuffer)p).content;
				return FluidCompat.isEmpty(stack1) || stack1.isFluidEqual(stack);
			}
		);
	}

	@Override
	protected short[] merge(FluidBuffer other) {
		max += other.max;
		if (FluidCompat.isEmpty(content)) content = other.content;
		else content.amount += FluidCompat.amount(other.content);
		return ArrayUtils.addAll(ports, other.ports);
	}

	public final static ResourceLocation MODEL = Main.rl("part/fluid_buffer");

	@Override
	protected ResourceLocation model() {
		return MODEL;
	}

	@Override
	public Object[] stateInfo() {
		return new Object[] {
			"state.rs_ctr2.fluid_buffer",
			'\\' + FluidCompat.name(content),
			FluidCompat.amount(content), max
		};
	}

	@Override
	public boolean dissassemble(World world, BlockPos pos) {
		content = null;
		return true;
	}

	//IItemHandler implementation: only needed for bucket interaction

	@Override
	public IFluidTankProperties[] getTankProperties() {
		return new IFluidTankProperties[] {new FluidTankProperties(content, max)};
	}

	@Override
	public int fill(FluidStack stack, boolean doFill) {
		if (doFill) return insert(stack, 0);
		if (stack == null) return 0;
		int n = FluidCompat.amount(content);
		return n == 0 || content.isFluidEqual(stack)
			? Math.min(max - n, stack.amount) : 0;
	}

	@Override
	public FluidStack drain(FluidStack resource, boolean doDrain) {
		return content != null && content.isFluidEqual(resource)
			? drain(resource.amount, doDrain)
			: null;
	}

	@Override
	public FluidStack drain(int maxDrain, boolean doDrain) {
		maxDrain = Math.min(maxDrain, FluidCompat.amount(content));
		if (maxDrain <= 0) return null;
		FluidStack stack = new FluidStack(content, maxDrain);
		if (doDrain) content = FluidCompat.withAmount(content, content.amount - maxDrain);
		return stack;
	}

}
