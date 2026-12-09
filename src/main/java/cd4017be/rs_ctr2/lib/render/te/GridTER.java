package cd4017be.rs_ctr2.lib.render.te;

import cd4017be.rs_ctr2.api.grid.IDynamicPart;
import cd4017be.rs_ctr2.lib.compat.IRenderTypeBuffer;
import cd4017be.rs_ctr2.lib.compat.MatrixStack;
import cd4017be.rs_ctr2.lib.tileentity.Grid;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**Renders the dynamic parts (lamps, switches, displays, labels ...) of microblock structures.
 * @author CD4017BE (1.12 port) */
@SideOnly(Side.CLIENT)
public class GridTER extends TileEntitySpecialRenderer<Grid> {

	private final IRenderTypeBuffer rtb = new IRenderTypeBuffer();

	@Override
	public void render(Grid te, double x, double y, double z, float t, int destroyStage, float alpha) {
		IDynamicPart[] parts = te.dynamicParts;
		if (parts == null) return;
		int light = te.getWorld().getCombinedLight(te.getPos(), 0);
		long o = te.opaque;
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xffff, light >>> 16);
		MatrixStack ms = new MatrixStack();
		for (IDynamicPart part : parts) part.render(ms, rtb, light, 0, t, o);
		rtb.endBatch();
		GlStateManager.popMatrix();
	}

	@Override
	public boolean isGlobalRenderer(Grid te) {
		return false;
	}

}
