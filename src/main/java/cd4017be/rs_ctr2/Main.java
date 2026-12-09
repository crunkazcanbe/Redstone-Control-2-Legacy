package cd4017be.rs_ctr2;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cd4017be.rs_ctr2.advancements.CircuitTestTrigger;
import cd4017be.rs_ctr2.advancements.ItemUsedOnBlockTrigger;
import cd4017be.rs_ctr2.advancements.TestLoader;
import cd4017be.rs_ctr2.api.grid.Link;
import cd4017be.rs_ctr2.lib.config.ModConfig;
import cd4017be.rs_ctr2.lib.network.GuiNetworkHandler;
import cd4017be.rs_ctr2.lib.network.SyncNetworkHandler;
import cd4017be.rs_ctr2.lib.tick.GateUpdater;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.ICriterionTrigger;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/**Redstone Control 2 Legacy - Forge 1.12.2 port of Redstone Control 2 (MC 1.16.5) by CD4017BE.
 * @author CD4017BE, 1.12 port: crunkazcanbe (made with AI, Claude Opus 5.5) */
@Mod(modid = Main.ID, name = "Redstone Control 2 Legacy", version = "0.1.0",
	acceptedMinecraftVersions = "[1.12.2]", dependencies = "after:jei;after:patchouli")
public class Main {

	public static final String ID = "rs_ctr2";
	public static final Logger LOG = LogManager.getLogger(ID);
	public static final ConfigServer SERVER_CFG = new ConfigServer();
	public static final CreativeTabs CREATIVE_TAB = new CreativeTabs(ID) {
		@Override
		public ItemStack getTabIconItem() {
			return new ItemStack(Content.logic_in);
		}
	};
	public static CircuitTestTrigger CIRCUIT_TEST_CRIT;
	public static ItemUsedOnBlockTrigger ITEM_USED_ON_BLOCK;

	@SidedProxy(clientSide = "cd4017be.rs_ctr2.ClientProxy", serverSide = "cd4017be.rs_ctr2.CommonProxy")
	public static CommonProxy proxy;

	public static ResourceLocation rl(String path) {
		return new ResourceLocation(ID, path);
	}

	@EventHandler
	public void preInit(FMLPreInitializationEvent ev) {
		ModConfig.CONFIG_DIR = ev.getModConfigurationDirectory();
		SERVER_CFG.register("RedstoneControl2");
		CIRCUIT_TEST_CRIT = registerTrigger(new CircuitTestTrigger());
		ITEM_USED_ON_BLOCK = registerTrigger(new ItemUsedOnBlockTrigger());
		LootTableList.register(rl("give_manual"));
		MinecraftForge.EVENT_BUS.register(new GridClickHandler());
		MinecraftForge.EVENT_BUS.register(new cd4017be.rs_ctr2.lib.tick.CircuitChunks());
		proxy.preInit();
	}

	@SuppressWarnings("unchecked")
	private static <T extends ICriterionTrigger<?>> T registerTrigger(T t) {
		try {
			java.lang.reflect.Method m = ReflectionHelper.findMethod(CriteriaTriggers.class, "register", "func_192118_a", ICriterionTrigger.class);
			return (T)m.invoke(null, t);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
	}

	@EventHandler
	public void init(FMLInitializationEvent ev) {
		GuiNetworkHandler.register();
		SyncNetworkHandler.register();
		TestLoader.load();
		proxy.init();
	}

	@EventHandler
	public void serverAboutToStart(FMLServerAboutToStartEvent ev) {
		GateUpdater.onServerStart(ev.getServer());
		SERVER_CFG.apply();
	}

	@EventHandler
	public void serverStarting(FMLServerStartingEvent ev) {
		ev.registerServerCommand(new GateUpdater.Command());
	}

	@EventHandler
	public void serverStarted(FMLServerStartedEvent ev) {
		Link.loadData(net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0));
	}

	@EventHandler
	public void serverStopped(FMLServerStoppedEvent ev) {
		GateUpdater.onServerStop();
		Link.clear();
	}

}
