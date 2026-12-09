package cd4017be.rs_ctr2.lib.compat;

import org.lwjgl.input.Keyboard;

import net.minecraft.client.gui.GuiScreen;

/**GLFW key names used by the 1.16 GUI code, mapped to 1.12 LWJGL2 key codes. */
public final class GLFW {

	public static final int
	GLFW_KEY_UNKNOWN = Keyboard.KEY_NONE,
	GLFW_KEY_0 = Keyboard.KEY_0, GLFW_KEY_1 = Keyboard.KEY_1, GLFW_KEY_2 = Keyboard.KEY_2,
	GLFW_KEY_3 = Keyboard.KEY_3, GLFW_KEY_4 = Keyboard.KEY_4, GLFW_KEY_5 = Keyboard.KEY_5,
	GLFW_KEY_6 = Keyboard.KEY_6, GLFW_KEY_7 = Keyboard.KEY_7, GLFW_KEY_8 = Keyboard.KEY_8,
	GLFW_KEY_9 = Keyboard.KEY_9,
	GLFW_KEY_A = Keyboard.KEY_A, GLFW_KEY_B = Keyboard.KEY_B, GLFW_KEY_C = Keyboard.KEY_C,
	GLFW_KEY_D = Keyboard.KEY_D, GLFW_KEY_E = Keyboard.KEY_E, GLFW_KEY_F = Keyboard.KEY_F,
	GLFW_KEY_V = Keyboard.KEY_V, GLFW_KEY_X = Keyboard.KEY_X,
	GLFW_KEY_BACKSPACE = Keyboard.KEY_BACK, GLFW_KEY_DELETE = Keyboard.KEY_DELETE,
	GLFW_KEY_ENTER = Keyboard.KEY_RETURN, GLFW_KEY_KP_ENTER = Keyboard.KEY_NUMPADENTER,
	GLFW_KEY_ESCAPE = Keyboard.KEY_ESCAPE, GLFW_KEY_TAB = Keyboard.KEY_TAB,
	GLFW_KEY_UP = Keyboard.KEY_UP, GLFW_KEY_DOWN = Keyboard.KEY_DOWN,
	GLFW_KEY_LEFT = Keyboard.KEY_LEFT, GLFW_KEY_RIGHT = Keyboard.KEY_RIGHT,
	GLFW_KEY_HOME = Keyboard.KEY_HOME, GLFW_KEY_END = Keyboard.KEY_END,
	GLFW_KEY_PAGE_UP = Keyboard.KEY_PRIOR, GLFW_KEY_PAGE_DOWN = Keyboard.KEY_NEXT;

	public static String glfwGetClipboardString(long w) {
		return GuiScreen.getClipboardString();
	}

	public static void glfwSetClipboardString(long w, String s) {
		GuiScreen.setClipboardString(s);
	}

	public static boolean hasShiftDown() { return GuiScreen.isShiftKeyDown(); }
	public static boolean hasControlDown() { return GuiScreen.isCtrlKeyDown(); }
	public static boolean hasAltDown() { return GuiScreen.isAltKeyDown(); }

}
