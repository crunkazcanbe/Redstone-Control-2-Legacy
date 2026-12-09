package cd4017be.rs_ctr2.lib.gui;

import static cd4017be.rs_ctr2.lib.gui.comp.IGuiComp.*;
import static cd4017be.rs_ctr2.lib.text.TooltipUtil.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.input.Mouse;

import cd4017be.rs_ctr2.lib.Lib;
import cd4017be.rs_ctr2.lib.compat.MatrixStack;
import cd4017be.rs_ctr2.lib.container.AdvancedContainer;
import cd4017be.rs_ctr2.lib.container.slot.SlotHolo;
import cd4017be.rs_ctr2.lib.gui.comp.GuiCompGroup;
import cd4017be.rs_ctr2.lib.network.GuiNetworkHandler;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;

/**Container screen built from {@link GuiCompGroup} components (1.12 port).
 * @author CD4017BE */
@SideOnly(Side.CLIENT)
public class ModularGui<T extends AdvancedContainer> extends GuiContainer {

	public static final ResourceLocation LIB_TEX = Lib.rl("textures/icons.png");

	/** whether to draw main title (&1) and player inventory title (&2) */
	protected byte drawTitles;
	private Slot lastClickSlot;
	public GuiCompGroup compGroup;
	public final Int2ObjectOpenHashMap<String> slotTooltips = new Int2ObjectOpenHashMap<>();
	public final T menu;
	public final InventoryPlayer inventory;
	public final ITextComponent title;
	protected int titleLabelX = 8, titleLabelY = 6, inventoryLabelX = 8, inventoryLabelY;
	private final MatrixStack ms = new MatrixStack();

	public ModularGui(T container, InventoryPlayer inv, ITextComponent name) {
		super(container);
		this.menu = container;
		this.inventory = inv;
		this.title = name;
		if (container.hasPlayerInv()) {
			this.drawTitles |= 2;
			Slot slot = container.getSlot(container.playerInvStart());
			inventoryLabelX = slot.xPos;
			inventoryLabelY = slot.yPos - 13;
		}
	}

	public ModularGui<T> setComps(GuiCompGroup comps, boolean title) {
		this.compGroup = comps;
		if (title) this.drawTitles |= 1;
		return this;
	}

	@Override
	public void initGui() {
		this.xSize = compGroup.w;
		this.ySize = compGroup.h;
		super.initGui();
		init(compGroup, guiLeft, guiTop);
		org.lwjgl.input.Keyboard.enableRepeatEvents(true);
	}

	public void init(GuiCompGroup comp, int x, int y) {
		comp.init(width, height, 0, fontRenderer);
		comp.position(x, y);
	}

	@Override
	public void onGuiClosed() {
		super.onGuiClosed();
		org.lwjgl.input.Keyboard.enableRepeatEvents(false);
	}

	@Override
	public void drawScreen(int mx, int my, float partialTicks) {
		drawDefaultBackground();
		super.drawScreen(mx, my, partialTicks);
		renderHoveredToolTip(mx, my);
		Slot hoveredSlot = getSlotUnderMouse();
		if (hoveredSlot != null && !(hoveredSlot.getHasStack() && mc.player.inventory.getItemStack().isEmpty())) {
			String s = slotTooltips.get(hoveredSlot.slotNumber);
			if (s != null)
				GuiUtils.drawHoveringText(convertText(translate(s)), mx, my, width, height, -1, fontRenderer);
		}
		GlStateManager.disableLighting();
		RenderHelper.disableStandardItemLighting();
		compGroup.drawOverlay(ms, mx, my);
		GlStateManager.color(1, 1, 1, 1);
	}

	@Override
	protected void drawGuiContainerForegroundLayer(int x, int y) {
		color(-1);
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mx, int my) {
		GlStateManager.color(1, 1, 1, 1);
		compGroup.drawBackground(ms, mx, my, partialTicks);
		if ((drawTitles & 1) != 0) fontRenderer.drawString(
			title.getFormattedText(), guiLeft + titleLabelX, guiTop + titleLabelY, 0x404040
		);
		if ((drawTitles & 2) != 0) fontRenderer.drawString(
			inventory.getDisplayName().getFormattedText(),
			guiLeft + inventoryLabelX, guiTop + inventoryLabelY, 0x404040
		);
		GlStateManager.color(1, 1, 1, 1);
	}

	@Override
	protected void mouseClicked(int x, int y, int b) throws IOException {
		if (!compGroup.mouseIn(x, y, b, A_DOWN))
			super.mouseClicked(x, y, b);
	}

	@Override
	protected void mouseClickMove(int x, int y, int b, long t) {
		if (compGroup.mouseIn(x, y, b, A_HOLD)) return;
		Slot slot = this.getSlotUnderMouse();
		ItemStack itemstack = mc.player.inventory.getItemStack();
		if (slot instanceof SlotHolo && slot != lastClickSlot) {
			ItemStack slotstack = slot.getStack();
			if (itemstack.isEmpty() || slotstack.isEmpty() || ItemHandlerHelper.canItemStacksStack(itemstack, slotstack))
				this.handleMouseClick(slot, slot.slotNumber, b, ClickType.PICKUP);
			lastClickSlot = slot;
			return;
		}
		lastClickSlot = slot;
		super.mouseClickMove(x, y, b, t);
	}

	@Override
	protected void mouseReleased(int x, int y, int b) {
		lastClickSlot = null;
		if (!compGroup.mouseIn(x, y, b, A_UP))
			super.mouseReleased(x, y, b);
	}

	@Override
	protected void keyTyped(char c, int k) throws IOException {
		if (!compGroup.keyIn(c, k, A_DOWN))
			super.keyTyped(c, k);
	}

	@Override
	public void handleMouseInput() throws IOException {
		int d = Mouse.getEventDWheel();
		if (d != 0) {
			int x = Mouse.getEventX() * width / mc.displayWidth;
			int y = height - Mouse.getEventY() * height / mc.displayHeight - 1;
			if (compGroup.mouseIn(x, y, d < 0 ? -1 : 1, A_SCROLL)) return;
		}
		super.handleMouseInput();
	}

	public void drawFormatInfo(MatrixStack stack, int x, int y, String key, Object... args) {
		drawHoveringText(convertText(format(key, args)), x, y, fontRenderer);
	}

	public void drawLocString(MatrixStack stack, int x, int y, int h, int c, String s, Object... args) {
		String[] text = format(s, args).split("\n");
		for (String l : text) {
			this.fontRenderer.drawString(l, x, y, c);
			y += h;
		}
	}

	public void drawStringCentered(MatrixStack stack, String s, int x, int y, int c) {
		this.fontRenderer.drawString(s, x - this.fontRenderer.getStringWidth(s) / 2, y, c);
	}

	public void renderFloatingItem(ItemStack stack, int x, int y, String altText){
		this.zLevel = 200.0F;
		itemRender.zLevel = 200.0F;
		net.minecraft.client.gui.FontRenderer font = stack.getItem().getFontRenderer(stack);
		if (font == null) font = this.fontRenderer;
		RenderHelper.enableGUIStandardItemLighting();
		itemRender.renderItemAndEffectIntoGUI(stack, x, y);
		itemRender.renderItemOverlayIntoGUI(font, stack, x, y, altText);
		RenderHelper.disableStandardItemLighting();
		this.zLevel = 0.0F;
		itemRender.zLevel = 0.0F;
	}

	/**
	 * posts a client side chat message
	 * @param msg message to post
	 */
	public void sendChat(String msg) {
		mc.player.sendMessage(new TextComponentString(msg));
	}

	public static void color(int c) {
		GlStateManager.enableBlend();
		GlStateManager.color((float)(c >> 16 & 0xff) / 255F, (float)(c >> 8 & 0xff) / 255F, (float)(c & 0xff) / 255F, (float)(c >> 24 & 0xff) / 255F);
	}

	/**
	 * sends a packet to the server that is addressed to this GUI's data provider and contains a single byte of payload.<br>
	 * (convenience method for handling button events)
	 * @param c value to send
	 */
	public void sendCommand(int c) {
		PacketBuffer buff = GuiNetworkHandler.preparePacket(inventorySlots);
		buff.writeByte(c);
		GuiNetworkHandler.GNH_INSTANCE.sendToServer(buff);
	}

	/**
	 * sends a packet to the server that is addressed to this GUI's data provider and contains the given values as payload.<br>
	 * (convenience method for handling button events)
	 * @param args data to send (supports: byte, short, int, long, float, double, String)
	 */
	public void sendPkt(Object... args) {
		PacketBuffer buff = GuiNetworkHandler.preparePacket(inventorySlots);
		for (Object arg : args) {
			if (arg instanceof Byte) buff.writeByte((Byte)arg);
			else if (arg instanceof Short) buff.writeShort((Short)arg);
			else if (arg instanceof Integer) buff.writeInt((Integer)arg);
			else if (arg instanceof Long) buff.writeLong((Long)arg);
			else if (arg instanceof Float) buff.writeFloat((Float)arg);
			else if (arg instanceof Double) buff.writeDouble((Double)arg);
			else if (arg instanceof String) buff.writeString((String)arg);
			else throw new IllegalArgumentException();
		}
		GuiNetworkHandler.GNH_INSTANCE.sendToServer(buff);
	}

}
