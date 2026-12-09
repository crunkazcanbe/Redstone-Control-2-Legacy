package cd4017be.rs_ctr2.lib.item;

import static cd4017be.rs_ctr2.lib.text.TooltipUtil.*;

import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import cd4017be.rs_ctr2.lib.config.ModConfig.ConfigValue;
import net.minecraft.block.Block;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**Item with translated (SHIFT / CTRL) tooltips: lang keys &lt;descId&gt;.tip and &lt;descId&gt;.ext
 * where descId is the 1.16 style "item.rs_ctr2.name" / "block.rs_ctr2.name".
 * @author CD4017BE (1.12 port) */
public class DocumentedItem extends Item {

	private Supplier<Object[]> tooltipArgs;
	protected CreativeTabs extraTab;
	private EnumRarity rarity;

	public DocumentedItem(Properties p) {
		p.apply(this);
		this.rarity = p.rarity;
	}

	public DocumentedItem tooltipArgs(Supplier<Object[]> tooltipArgs) {
		this.tooltipArgs = tooltipArgs;
		return this;
	}

	public DocumentedItem tooltipArgs(ConfigValue<?>... tooltipArgs) {
		return tooltipArgs(new ConfigArgs(tooltipArgs));
	}

	public DocumentedItem tab(CreativeTabs extraTab) {
		this.extraTab = extraTab;
		return this;
	}

	/**@return 1.16 style description id */
	public static String descId(Item item) {
		String ns = item.getRegistryName().getResourceDomain(), p = item.getRegistryName().getResourcePath();
		return (item instanceof ItemBlock ? "block." : "item.") + ns + "." + p;
	}

	public String getDescriptionId() {
		return descId(this);
	}

	public String getDescriptionId(ItemStack stack) {
		return getDescriptionId();
	}

	@Override
	public String getItemStackDisplayName(ItemStack stack) {
		return translate(getDescriptionId(stack));
	}

	@Override
	public EnumRarity getRarity(ItemStack stack) {
		return rarity != null ? rarity : super.getRarity(stack);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
		addInformation(getDescriptionId(), tooltipArgs, tooltip);
		super.addInformation(stack, world, tooltip, flag);
	}

	public static void addInformation(String key, Supplier<Object[]> tooltipArgs, List<String> tooltip) {
		String key1;
		String gray = TextFormatting.GRAY.toString();
		if (hasTranslation(key1 = key + ".tip"))
			if (showShiftHint())
				for (String s : translate(key1).split("\n"))
					tooltip.add(gray + s);
			else tooltip.add(translate("rs_ctr2.info"));
		if (hasTranslation(key1 = key + ".ext"))
			if (showAltHint())
				for (String s : format(key1,
					tooltipArgs == null ? new Object[0] : tooltipArgs.get()
				).split("\n"))
					tooltip.add(gray + s);
			else tooltip.add(translate("rs_ctr2.ext"));
	}

	@Override
	public CreativeTabs[] getCreativeTabs() {
		if (extraTab == null) return super.getCreativeTabs();
		return new CreativeTabs[] {getCreativeTab(), extraTab};
	}

	public static class ConfigArgs implements Supplier<Object[]> {
		private final ConfigValue<?>[] cfg;

		public ConfigArgs(ConfigValue<?>... cfg) {
			this.cfg = cfg;
		}

		@Override
		public Object[] get() {
			Object[] args = new Object[cfg.length];
			for (int i = 0; i < args.length; i++)
				args[i] = cfg[i].get();
			return args;
		}
	}

	/**1.16 Item.Properties stand-in */
	public static class Properties {
		CreativeTabs tab;
		int stackSize = 64;
		EnumRarity rarity;
		public Object ister;

		public Properties tab(CreativeTabs tab) {
			this.tab = tab;
			return this;
		}

		public Properties stacksTo(int n) {
			this.stackSize = n;
			return this;
		}

		public Properties rarity(EnumRarity r) {
			this.rarity = r;
			return this;
		}

		public Properties setISTER(Object o) {
			this.ister = o;
			return this;
		}

		public void apply(Item item) {
			if (tab != null) item.setCreativeTab(tab);
			item.setMaxStackSize(stackSize);
		}

		public void apply(Block block) {
			if (tab != null) block.setCreativeTab(tab);
		}
	}

}
