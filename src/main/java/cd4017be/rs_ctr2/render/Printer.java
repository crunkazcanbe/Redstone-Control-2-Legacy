package cd4017be.rs_ctr2.render;

import cd4017be.rs_ctr2.lib.compat.IRenderTypeBuffer;
import cd4017be.rs_ctr2.lib.compat.Matrix4f;
import cd4017be.rs_ctr2.lib.compat.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**Text output on a matrix-transformed plane (1.12: immediate GL font drawing).
 * @author CD4017BE (1.12 port) */
@SideOnly(Side.CLIENT)
public class Printer {

	public final FontRenderer fr;
	private final Matrix4f mat;
	private final int light;
	public int x, y, color = -1;

	public Printer(IRenderTypeBuffer rtb, MatrixStack mat, int light) {
		this.fr = Minecraft.getMinecraft().fontRenderer;
		this.mat = mat.last().pose().copy();
		this.light = light;
	}

	public Printer col(int x) {
		this.x = x;
		return this;
	}

	public Printer row(int y) {
		this.y = y;
		return this;
	}

	public Printer color(int c) {
		color = c;
		return this;
	}

	public Printer nl() {
		y += fr.FONT_HEIGHT;
		x = 0;
		return this;
	}

	private void begin() {
		MatrixStack.glPush(mat);
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xffff, light >>> 16);
		GlStateManager.disableLighting();
		GlStateManager.depthMask(false);
	}

	private void end() {
		GlStateManager.depthMask(true);
		GlStateManager.color(1, 1, 1, 1);
		MatrixStack.glPop();
	}

	public Printer print(String s) {
		begin();
		x = fr.drawString(s, x, y, color, false);
		end();
		return this;
	}

	public void print(ITextComponent t, int w) {
		begin();
		for (String s : fr.listFormattedStringToWidth(t.getFormattedText(), w)) {
			fr.drawString(s, x, y, color, false);
			y += fr.FONT_HEIGHT;
		}
		end();
	}

	public void print(String t, int w) {
		begin();
		for (String s : fr.listFormattedStringToWidth(t, w)) {
			fr.drawString(s, x, y, color, false);
			y += fr.FONT_HEIGHT;
		}
		end();
	}

}
