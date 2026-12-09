package cd4017be.rs_ctr2.lib.container;

import java.util.ArrayList;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**1.16 ContainerType stand-in: creates the client side container from the
 * open-GUI packet and the matching screen.
 * @author CD4017BE */
public final class ContainerType<T extends Container> {

	public static final ArrayList<ContainerType<?>> TYPES = new ArrayList<>();

	@FunctionalInterface
	public interface Factory<T extends Container> {
		T create(int id, InventoryPlayer inv, PacketBuffer extra);
	}

	@FunctionalInterface
	public interface ScreenFactory<T extends Container> {
		GuiScreen create(T container, InventoryPlayer inv, ITextComponent title);
	}

	public final Factory<T> factory;
	public final int id;
	public final String name;
	private Object screen;

	public ContainerType(String name, Factory<T> factory) {
		this.factory = factory;
		this.name = name;
		this.id = TYPES.size();
		TYPES.add(this);
	}

	public static <T extends Container> ContainerType<T> create(String name, Factory<T> factory) {
		return new ContainerType<>(name, factory);
	}

	@SideOnly(Side.CLIENT)
	public void setScreen(ScreenFactory<T> f) {
		this.screen = f;
	}

	@SuppressWarnings("unchecked")
	@SideOnly(Side.CLIENT)
	public GuiScreen makeScreen(Container c, InventoryPlayer inv, ITextComponent title) {
		return screen == null ? null : ((ScreenFactory<T>)screen).create((T)c, inv, title);
	}

	public interface IHasType {
		ContainerType<?> getType();
	}

}
