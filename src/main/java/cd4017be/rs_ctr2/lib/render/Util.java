package cd4017be.rs_ctr2.lib.render;

/**@author CD4017BE (trimmed for the 1.12 port) */
public class Util {

	/**@param c ARGB color
	 * @return ABGR color as used in vertex data */
	public static int RGBtoBGR(int c) {
		return c & 0xff00ff00 | c << 16 & 0xff0000 | c >> 16 & 0xff;
	}

}
