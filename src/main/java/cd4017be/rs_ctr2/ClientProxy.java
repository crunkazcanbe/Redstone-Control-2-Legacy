package cd4017be.rs_ctr2;

import static cd4017be.rs_ctr2.Content.*;
import static cd4017be.rs_ctr2.Main.rl;
import static cd4017be.rs_ctr2.lib.render.GridModels.addSpecialModel;

import cd4017be.rs_ctr2.container.*;
import cd4017be.rs_ctr2.container.gui.GuiRAM;
import cd4017be.rs_ctr2.lib.container.ContainerAssembler;
import cd4017be.rs_ctr2.lib.container.ContainerGrid;
import cd4017be.rs_ctr2.lib.render.GridModels;
import cd4017be.rs_ctr2.lib.render.model.RcpModelLoader;
import cd4017be.rs_ctr2.lib.render.te.GridTER;
import cd4017be.rs_ctr2.lib.tileentity.Grid;
import cd4017be.rs_ctr2.part.*;
import cd4017be.rs_ctr2.render.FrameRenderer;
import cd4017be.rs_ctr2.render.SignalProbeRenderer;
import cd4017be.rs_ctr2.tileentity.FrameController;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/**@author CD4017BE (1.12 port) */
@EventBusSubscriber(modid = Main.ID, value = Side.CLIENT)
public class ClientProxy extends CommonProxy {

	@Override
	public void preInit() {
		ModelLoaderRegistry.registerLoader(RcpModelLoader.INSTANCE);
		MinecraftForge.EVENT_BUS.register(GridModels.MODELS);
	}

	@Override
	public void init() {
		cONSTANT.setScreen(ContainerConstant::setupGui);
		bIT_SHUFFLE.setScreen(ContainerBitShuffle::setupGui);
		aUTOCRAFT.setScreen(ContainerAutoCraft::setupGui);
		mEMORY.setScreen(GuiRAM::new);
		iTEM_PLACER.setScreen(ContainerItemPlacer::setupGui);
		iTEM_FILTER.setScreen(ContainerItemFilter::setupGui);
		iTEM_BUFFER.setScreen(ContainerItemBuffer::setupGui);
		lABEL.setScreen(ContainerLabel::setupGui);
		bUTTON.setScreen(ContainerButton::setupGui);
		cIRCUIT_TESTER.setScreen(ContainerCircuitTest::setupGui);
		aSSEMBLER.setScreen(ContainerAssembler::setupGui);
		gRID.setScreen(ContainerGrid::setupGui);
		net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(FrameController.class, new FrameRenderer());
		net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(Grid.class, new GridTER());
	}

	@SubscribeEvent
	public static void registerModels(ModelRegistryEvent ev) {
		for (Item item : ForgeRegistries.ITEMS)
			if (item.getRegistryName().getResourceDomain().equals(Main.ID))
				ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
		ModelLoader.setCustomStateMapper(GRID1, new StateMapperBase() {
			@Override
			protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
				return new ModelResourceLocation(rl("grid"), "normal");
			}
		});
		probe.setTileEntityItemStackRenderer(new SignalProbeRenderer());
		addSpecialModel(SignalProbeRenderer.baseModel(probe));
		for (ResourceLocation loc : Cable.MODELS)
			if (loc != null) addSpecialModel(loc);
		for (ResourceLocation loc : GridModels.PORTS) addSpecialModel(loc);
		addSpecialModel(Battery.MODEL);
		addSpecialModel(SolarCell.MODEL);
		addSpecialModel(Memory.MODEL);
		addSpecialModel(ItemBuffer.MODEL);
		addSpecialModel(FluidBuffer.MODEL);
		addSpecialModel(Label.MODEL);
		addSpecialModel(Switch.BASE);
		addSpecialModel(Switch.OFF);
		addSpecialModel(Switch.ON);
		addSpecialModel(LED.LED);
		addSpecialModel(Button.OFF);
		addSpecialModel(Button.ON);
		ExtendablePart.registerModels(switch_array);
		ExtendablePart.registerModels(_7segment);
		for (int i = 0; i < 16; i++)
			addSpecialModel(_7Segment.MODELS[i] = rl("part/7seg" + Integer.toHexString(i)));
	}

	/** captures the transform type for the signal probe TEISR */
	@SubscribeEvent
	public static void onModelBake(net.minecraftforge.client.event.ModelBakeEvent ev) {
		ModelResourceLocation loc = new ModelResourceLocation(rl("probe"), "inventory");
		net.minecraft.client.renderer.block.model.IBakedModel m = ev.getModelRegistry().getObject(loc);
		if (m == null) return;
		ev.getModelRegistry().putObject(loc, new net.minecraftforge.client.model.BakedModelWrapper<net.minecraft.client.renderer.block.model.IBakedModel>(m) {
			@Override
			public org.apache.commons.lang3.tuple.Pair<? extends net.minecraft.client.renderer.block.model.IBakedModel, javax.vecmath.Matrix4f>
			handlePerspective(net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType type) {
				SignalProbeRenderer.TRANSFORM = type;
				org.apache.commons.lang3.tuple.Pair<? extends net.minecraft.client.renderer.block.model.IBakedModel, javax.vecmath.Matrix4f> p = originalModel.handlePerspective(type);
				return org.apache.commons.lang3.tuple.Pair.of(this, p.getRight());
			}
		});
	}

	private long lastClick;

	@Override
	public boolean leftClickCooldown() {
		long t = net.minecraft.client.Minecraft.getMinecraft().world.getTotalWorldTime();
		if (t - lastClick < 5) return false;
		lastClick = t;
		return true;
	}

	@SuppressWarnings("unused")
	private static void unused(Block b) {}

}
