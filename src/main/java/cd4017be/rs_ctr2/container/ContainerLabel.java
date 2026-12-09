package cd4017be.rs_ctr2.container;


import net.minecraft.entity.player.InventoryPlayer;
import static cd4017be.rs_ctr2.Content.lABEL;

import java.util.function.Supplier;

import cd4017be.rs_ctr2.lib.container.AdvancedContainer;
import cd4017be.rs_ctr2.lib.gui.ModularGui;
import cd4017be.rs_ctr2.lib.gui.comp.GuiFrame;
import cd4017be.rs_ctr2.lib.gui.comp.TextField;
import cd4017be.rs_ctr2.lib.network.StateSyncAdv;
import cd4017be.rs_ctr2.Main;
import cd4017be.rs_ctr2.part.Label;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;


/**
 * @author CD4017BE */
public class ContainerLabel extends AdvancedContainer {

	public ContainerLabel(int id, InventoryPlayer inv, PacketBuffer pkt) {
		super(lABEL, id, inv, StateSyncAdv.of(true, Label.class), 0);
	}

	public ContainerLabel(int id, InventoryPlayer inv, Label part) {
		super(lABEL, id, inv, StateSyncAdv.of(false, part), 0);
	}

	public static final ResourceLocation TEX = Main.rl("textures/gui/parts.png");

	@SideOnly(Side.CLIENT)
	public ModularGui<ContainerLabel> setupGui(InventoryPlayer inv, ITextComponent name) {
		Supplier<String> text = sync.objGetter("text");
		
		ModularGui<ContainerLabel> gui = new ModularGui<>(this, inv, name);
		GuiFrame frame = new GuiFrame(gui, 136, 51, 1)
		.background(TEX, 86, 0).title("gui.rs_ctr2.label", 0.5F);
		
		new TextField(frame, 120, 27, 8, 16, 256, text, t -> gui.sendPkt(t))
		.allowFormat().multiline();
		return gui.setComps(frame, false);
	}

}
