package cd4017be.rs_ctr2;

import static cd4017be.rs_ctr2.lib.block.BlockTE.flags;
import static cd4017be.rs_ctr2.lib.property.PropertyOrientation.HOR_AXIS;
import static cd4017be.rs_ctr2.Main.*;

import java.util.function.Supplier;

import cd4017be.rs_ctr2.api.grid.GridPart;
import cd4017be.rs_ctr2.api.grid.port.*;
import cd4017be.rs_ctr2.block.AccessPipe;
import cd4017be.rs_ctr2.container.*;
import cd4017be.rs_ctr2.item.*;
import cd4017be.rs_ctr2.part.*;
import cd4017be.rs_ctr2.tileentity.*;
import cd4017be.rs_ctr2.lib.block.BlockGrid;
import cd4017be.rs_ctr2.lib.block.BlockTE;
import cd4017be.rs_ctr2.lib.block.OrientedBlock;
import cd4017be.rs_ctr2.lib.container.ContainerAssembler;
import cd4017be.rs_ctr2.lib.container.ContainerGrid;
import cd4017be.rs_ctr2.lib.container.ContainerType;
import cd4017be.rs_ctr2.lib.item.*;
import cd4017be.rs_ctr2.lib.part.OrientedPart;
import cd4017be.rs_ctr2.lib.templates.BaseSound;
import cd4017be.rs_ctr2.lib.tileentity.Assembler;
import cd4017be.rs_ctr2.lib.tileentity.Grid;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent.Register;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry.ObjectHolder;

/**Registers all added game content (RC2 + the bundled CD4017BE_lib microblock content).
 * Block -> ALL_UPPERCASE, Item -> all_lowercase (filled by @ObjectHolder like in 1.16),
 * container types -> fIRST_LOWERCASE_REMAINING_UPPERCASE.
 * @author CD4017BE (1.12 port) */
@EventBusSubscriber(modid = Main.ID)
@ObjectHolder(value = Main.ID)
public class Content {

	// blocks:
	public static final OrientedBlock<AutoCrafter> AUTOCRAFT = null;
	public static final OrientedBlock<BlockBreaker> BLOCK_BREAKER = null;
	public static final OrientedBlock<ItemPlacer> ITEM_PLACER = null;
	public static final OrientedBlock<PipeController> PIPE_CONTROLLER = null;
	public static final OrientedBlock<FrameController> FRAME_CONTROLLER = null;
	public static final AccessPipe ACCESS_PIPE = null;
	public static final BlockTE<Frame> FRAME = null;
	public static final OrientedBlock<CircuitTester> CIRCUIT_TESTER = null;
	public static final BlockTE<Assembler> ASSEMBLER = null;
	public static final BlockGrid GRID = null, GRID1 = null;

	// items:
	public static final DocumentedBlockItem
	autocraft = null, block_breaker = null, item_placer = null,
	pipe_controller = null, frame_controller = null;
	public static final DocumentedBlockItem frame = null, access_pipe = null;
	public static final DocumentedBlockItem circuit_tester = null, assembler = null;
	public static final GridHostItem grid = null;
	public static final MicroBlockItem microblock = null;

	public static final SignalProbeItem probe = null;
	public static final CableItem
	data_cable = null, power_cable = null, item_cable = null, fluid_cable = null, block_cable = null;
	public static final OrientedPartItem<?>
	analog_in = null, logic_in = null, analog_out = null, logic_out = null,
	comp_in = null, power_io = null, item_io = null, fluid_io = null, block_io = null,
	splitter = null, power_splitter = null, item_splitter = null, fluid_splitter = null, block_splitter = null,
	not_gate = null, clock = null, constant = null, and_filter = null, const_inc = null,
	or_gate = null, and_gate = null, nor_gate = null, nand_gate = null,
	xor_gate = null, schmitt_trigger = null, delay = null, comparator = null,
	sr_latch = null, data_mux = null, clamp_gate = null, or_buffer = null,
	bit_shift = null, sum_gate = null, product_gate = null, division_gate = null,
	neg_gate = null, counter = null, mem_read = null, mem_write = null,
	transformer = null, item_mover = null, fluid_mover = null,
	item_filter = null, item_counter = null, item_dropper = null,
	fluid_filter = null, fluid_counter = null, power_counter = null,
	switcH = null, led = null, switch_array = null, led_array = null,
	_7segment = null, bcd_converter = null, label = null, button = null,
	hardness_sensor = null, growth_sensor = null;
	public static final WirelessItem
	data_send = null, data_recv = null, block_send = null, block_recv = null;
	public static final MultiblockItem<Battery> battery = null;
	public static final MultiblockItem<SolarCell> solarcell = null;
	public static final MultiblockItem<Memory> memory = null;
	public static final MultiblockItem<ItemBuffer> item_buffer = null;
	public static final MultiblockItem<FluidBuffer> fluid_buffer = null;

	// containers (not registry objects in 1.12):
	public static ContainerType<ContainerConstant> cONSTANT = ContainerType.create("constant", ContainerConstant::new);
	public static ContainerType<ContainerBitShuffle> bIT_SHUFFLE = ContainerType.create("bit_shuffle", ContainerBitShuffle::new);
	public static ContainerType<ContainerAutoCraft> aUTOCRAFT = ContainerType.create("autocraft", ContainerAutoCraft::new);
	public static ContainerType<ContainerMemory> mEMORY = ContainerType.create("memory", ContainerMemory::new);
	public static ContainerType<ContainerItemPlacer> iTEM_PLACER = ContainerType.create("item_placer", ContainerItemPlacer::new);
	public static ContainerType<ContainerItemFilter> iTEM_FILTER = ContainerType.create("item_filter", ContainerItemFilter::new);
	public static ContainerType<ContainerItemBuffer> iTEM_BUFFER = ContainerType.create("item_buffer", ContainerItemBuffer::new);
	public static ContainerType<ContainerLabel> lABEL = ContainerType.create("label", ContainerLabel::new);
	public static ContainerType<ContainerButton> bUTTON = ContainerType.create("button", ContainerButton::new);
	public static ContainerType<ContainerCircuitTest> cIRCUIT_TESTER = ContainerType.create("circuit_tester", ContainerCircuitTest::new);
	public static ContainerType<ContainerAssembler> aSSEMBLER = ContainerType.create("assembler", ContainerAssembler::new);
	public static ContainerType<ContainerGrid> gRID = ContainerType.create("grid", ContainerGrid::new);

	//sounds:
	public static final BaseSound SWITCH_FLIp = null, BUTTON_PRESs = null, BUTTON_RELEASe = null;

	private static <T extends BlockTE<?>> T block(T b, String id, float hardness) {
		b.setRegistryName(rl(id));
		b.setUnlocalizedName(ID + "." + id);
		b.setHardness(hardness);
		b.setResistance(6F);
		b.setSound(SoundType.STONE);
		b.setHarvestLevel("pickaxe", 0);
		return b;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static <T extends net.minecraft.tileentity.TileEntity> BlockTE<T> te(BlockTE<T> b, Class<T> c, Supplier<T> f) {
		b.setTE(c, f);
		return b;
	}

	@SubscribeEvent
	public static void registerBlocks(Register<Block> ev) {
		Material p = Material.ROCK;
		ev.getRegistry().registerAll(
			block(te(new OrientedBlock<>(p, flags(AutoCrafter.class), HOR_AXIS), AutoCrafter.class, AutoCrafter::new), "autocraft", 1.5F),
			block(te(new OrientedBlock<>(p, flags(BlockBreaker.class), HOR_AXIS), BlockBreaker.class, BlockBreaker::new), "block_breaker", 1.5F),
			block(te(new OrientedBlock<>(p, flags(ItemPlacer.class), HOR_AXIS), ItemPlacer.class, ItemPlacer::new), "item_placer", 1.5F),
			block(te(new OrientedBlock<>(p, flags(PipeController.class), HOR_AXIS), PipeController.class, PipeController::new), "pipe_controller", 1.5F),
			block(te(new OrientedBlock<>(p, flags(FrameController.class), HOR_AXIS), FrameController.class, FrameController::new), "frame_controller", 1.5F),
			new AccessPipe().setRegistryName(rl("access_pipe")).setUnlocalizedName(ID + ".access_pipe"),
			block(te(new cd4017be.rs_ctr2.lib.block.BlockTEModeled<>(p, flags(Frame.class)), Frame.class, Frame::new), "frame", 1.5F),
			block(te(new OrientedBlock<>(p, flags(CircuitTester.class), HOR_AXIS), CircuitTester.class, CircuitTester::new), "circuit_tester", 1.5F),
			block(te(new BlockTE<>(p, flags(Assembler.class)), Assembler.class, Assembler::new), "assembler", 1.5F),
			block(te(new BlockGrid(false), Grid.class, Grid::new), "grid", 1.25F),
			block(te(new BlockGrid(true), Grid.class, Grid::new), "grid1", 1.5F)
		);
		GameRegistry.registerTileEntity(AutoCrafter.class, rl("autocraft"));
		GameRegistry.registerTileEntity(BlockBreaker.class, rl("block_breaker"));
		GameRegistry.registerTileEntity(ItemPlacer.class, rl("item_placer"));
		GameRegistry.registerTileEntity(PipeController.class, rl("pipe_controller"));
		GameRegistry.registerTileEntity(FrameController.class, rl("frame_controller"));
		GameRegistry.registerTileEntity(Frame.class, rl("frame"));
		GameRegistry.registerTileEntity(CircuitTester.class, rl("circuit_tester"));
		GameRegistry.registerTileEntity(Assembler.class, rl("assembler"));
		GameRegistry.registerTileEntity(Grid.class, rl("grid"));
	}

	@SubscribeEvent
	public static void registerItems(Register<Item> ev) {
		GridPart.GRID_HOST_BLOCK = GRID.getDefaultState();
		// use redstone tab so recipes don't appear under miscellaneous
		DocumentedItem.Properties rs = new DocumentedItem.Properties().tab(CreativeTabs.REDSTONE);
		DocumentedItem.Properties probe = new DocumentedItem.Properties().tab(CreativeTabs.TOOLS).stacksTo(1);
		DocumentedItem.Properties p = new DocumentedItem.Properties().tab(CREATIVE_TAB);
		ev.getRegistry().registerAll(
			new DocumentedBlockItem(AUTOCRAFT, p).tooltipArgs(SERVER_CFG.craft),
			new DocumentedBlockItem(BLOCK_BREAKER, p).tooltipArgs(SERVER_CFG.block_break, SERVER_CFG.hardness_break),
			new DocumentedBlockItem(ITEM_PLACER, p).tooltipArgs(SERVER_CFG.item_place),
			new DocumentedBlockItem(PIPE_CONTROLLER, p).tooltipArgs(SERVER_CFG.pipe_limit),
			new DocumentedBlockItem(FRAME_CONTROLLER, p),
			new DocumentedBlockItem(ACCESS_PIPE, p),
			new DocumentedBlockItem(FRAME, p).tooltipArgs(SERVER_CFG.frame_range, SERVER_CFG.device_range),
			new DocumentedBlockItem(CIRCUIT_TESTER, p),
			new SignalProbeItem(probe).tab(CREATIVE_TAB).setRegistryName(rl("probe")),
			new CableItem(rs, ISignalReceiver.TYPE_ID).tab(CREATIVE_TAB).setRegistryName(rl("data_cable")),
			new CableItem(rs, IEnergyAccess.TYPE_ID).tab(CREATIVE_TAB).setRegistryName(rl("power_cable")),
			new CableItem(rs, IInventoryAccess.TYPE_ID).tab(CREATIVE_TAB).setRegistryName(rl("item_cable")),
			new CableItem(rs, IFluidAccess.TYPE_ID).tab(CREATIVE_TAB).setRegistryName(rl("fluid_cable")),
			new CableItem(rs, IBlockSupplier.TYPE_ID).tab(CREATIVE_TAB).setRegistryName(rl("block_cable")),
			orientedPart("analog_in", rs, AnalogIn::new),
			orientedPart("logic_in", rs, LogicIn::new),
			orientedPart("comp_in", rs, ComparatorIn::new),
			orientedPart("analog_out", rs, AnalogOut::new),
			orientedPart("logic_out", rs, LogicOut::new),
			orientedPart("power_io", rs, PowerIO::new),
			orientedPart("item_io", rs, ItemIO::new),
			orientedPart("fluid_io", rs, FluidIO::new),
			orientedPart("block_io", rs, BlockIO::new),
			orientedPart("splitter", rs, Splitter::new).tooltipArgs(SERVER_CFG.rec_data),
			orientedPart("power_splitter", rs, SplitterP::new).tooltipArgs(SERVER_CFG.rec_power),
			orientedPart("item_splitter", rs, SplitterI::new).tooltipArgs(SERVER_CFG.rec_item),
			orientedPart("fluid_splitter", rs, SplitterF::new).tooltipArgs(SERVER_CFG.rec_fluid),
			orientedPart("block_splitter", rs, SplitterB::new).tooltipArgs(SERVER_CFG.rec_block),
			orientedPart("not_gate", rs, NotGate::new),
			orientedPart("clock", rs, Clock::new),
			orientedPart("constant", rs, Constant::new),
			orientedPart("and_filter", rs, BitShuffle::new),
			orientedPart("const_inc", rs, ConstInc::new),
			orientedPart("or_gate", rs, OrGate::new),
			orientedPart("and_gate", rs, AndGate::new),
			orientedPart("nor_gate", rs, NorGate::new),
			orientedPart("nand_gate", rs, NandGate::new),
			orientedPart("xor_gate", rs, XorGate::new),
			orientedPart("schmitt_trigger", rs, SchmittTrigger::new),
			orientedPart("delay", rs, Delay::new),
			orientedPart("comparator", rs, Comparator::new),
			orientedPart("sr_latch", rs, SRLatch::new),
			orientedPart("data_mux", rs, DataMux::new),
			orientedPart("clamp_gate", rs, ClampGate::new),
			orientedPart("or_buffer", rs, OrBuffer::new),
			orientedPart("bit_shift", rs, BitShift::new),
			orientedPart("sum_gate", rs, SumGate::new),
			orientedPart("product_gate", rs, MultiplyGate::new),
			orientedPart("division_gate", rs, DivisionGate::new),
			orientedPart("neg_gate", rs, Negate::new),
			orientedPart("counter", rs, Counter::new),
			orientedPart("mem_read", rs, MemRead::new),
			orientedPart("mem_write", rs, MemWrite::new),
			orientedPart("transformer", rs, Transformer::new),
			orientedPart("item_mover", rs, ItemMover::new).tooltipArgs(SERVER_CFG.move_item),
			orientedPart("fluid_mover", rs, FluidMover::new).tooltipArgs(SERVER_CFG.move_fluid),
			orientedPart("item_filter", rs, ItemFilter::new),
			orientedPart("item_counter", rs, ItemCounter::new),
			orientedPart("item_dropper", rs, ItemDropper::new),
			orientedPart("fluid_filter", rs, FluidFilter::new),
			orientedPart("fluid_counter", rs, FluidCounter::new),
			orientedPart("power_counter", rs, EnergyCounter::new),
			orientedPart("label", rs, Label::new),
			orientedPart("button", rs, Button::new),
			orientedPart("switch", rs, Switch::new),
			orientedPart("led", rs, LED::new),
			orientedPart("switch_array", rs, SwitchArray::new),
			orientedPart("led_array", rs, LEDArray::new),
			orientedPart("_7segment", rs, _7Segment::new),
			orientedPart("bcd_converter", rs, BCDConverter::new),
			orientedPart("hardness_sensor", rs, HardnessSensor::new),
			orientedPart("growth_sensor", rs, GrowthSensor::new),
			new MultiblockItem<>(p, Battery::new).tooltipArgs(SERVER_CFG.battery_cap).setRegistryName(rl("battery")),
			new MultiblockItem<>(p, SolarCell::new).tooltipArgs(SERVER_CFG.solar_power, SERVER_CFG.daytime).setRegistryName(rl("solarcell")),
			new MultiblockItem<>(p, Memory::new).tooltipArgs(SERVER_CFG.memory_size).setRegistryName(rl("memory")),
			new MultiblockItem<>(p, ItemBuffer::new).tooltipArgs(SERVER_CFG.item_buffer_size).setRegistryName(rl("item_buffer")),
			new MultiblockItem<>(p, FluidBuffer::new).tooltipArgs(SERVER_CFG.fluid_buffer_size).setRegistryName(rl("fluid_buffer")),
			item(p, "corerope1"), item(p, "corerope2"),
			new GridHostItem(GRID, p),
			new MicroBlockItem(p).setRegistryName(rl("microblock")),
			new DocumentedBlockItem(ASSEMBLER, p)
		);
		new WirelessItem(rs, WirelessData::new, ISignalReceiver.TYPE_ID)
		.register(ev.getRegistry(), rl("data_send"), rl("data_recv"));
		new WirelessItem(rs, WirelessBlock::new, IBlockSupplier.TYPE_ID)
		.register(ev.getRegistry(), rl("block_send"), rl("block_recv"));
	}

	private static <T extends OrientedPart> OrientedPartItem<T> orientedPart(
		String id, DocumentedItem.Properties p, Supplier<T> factory
	) {
		OrientedPartItem<T> item = new OrientedPartItem<>(p, factory);
		item.setRegistryName(rl(id));
		return item;
	}

	private static Item item(DocumentedItem.Properties p, String id) {
		return new DocumentedItem(p).setRegistryName(rl(id));
	}

	@SubscribeEvent
	public static void registerSounds(Register<SoundEvent> ev) {
		ev.getRegistry().registerAll(
			new BaseSound(rl("switch_flip")),
			new BaseSound(rl("button_press")),
			new BaseSound(rl("button_release"))
		);
	}

}
