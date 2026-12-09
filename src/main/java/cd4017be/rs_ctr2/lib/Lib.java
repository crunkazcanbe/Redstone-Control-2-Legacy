package cd4017be.rs_ctr2.lib;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cd4017be.rs_ctr2.Main;
import net.minecraft.util.ResourceLocation;

/**Bundled part of CD4017BE_lib 1.16 (microblock system), relocated into Redstone Control 2 Legacy.
 * @author CD4017BE */
public class Lib {

	public static final String ID = Main.ID;
	public static final boolean DEV_DEBUG = false;
	public static final Logger LOG = LogManager.getLogger("rs_ctr2_lib");

	/** client config stand-ins */
	public static final class CFG_CLIENT {
		/** show the main tooltip only with SHIFT */
		public static boolean shiftForMainTooltip = true;
	}

	public static final class CFG_SERVER {
		public static boolean canCutBlocks = true, canReplicate = true, fakePlayerAdvancements = false;
	}

	public static final class CFG_COMMON {
		public static int packet_chain_threshold = 4;
	}

	public static ResourceLocation rl(String path) {
		return new ResourceLocation(ID, path);
	}

}
