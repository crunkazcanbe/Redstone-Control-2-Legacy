package cd4017be.rs_ctr2.lib.item;

import static cd4017be.rs_ctr2.lib.text.TooltipUtil.translate;

import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import cd4017be.rs_ctr2.lib.config.ModConfig.ConfigValue;
import cd4017be.rs_ctr2.lib.item.DocumentedItem.ConfigArgs;
import net.minecraft.block.Block;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**@author CD4017BE (1.12 port) */
public class DocumentedBlockItem extends ItemBlock {

	private Supplier<Object[]> tooltipArgs;

	public DocumentedBlockItem(Block id, DocumentedItem.Properties p) {
		super(id);
		this.setRegistryName(id.getRegistryName());
		p.apply(this);
		p.apply(id);
	}

	public DocumentedBlockItem tooltipArgs(Supplier<Object[]> tooltipArgs) {
		this.tooltipArgs = tooltipArgs;
		return this;
	}

	public DocumentedBlockItem tooltipArgs(ConfigValue<?>... tooltipArgs) {
		return tooltipArgs(new ConfigArgs(tooltipArgs));
	}

	public String getDescriptionId() {
		return DocumentedItem.descId(this);
	}

	@Override
	public String getItemStackDisplayName(ItemStack stack) {
		return translate(getDescriptionId());
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
		DocumentedItem.addInformation(getDescriptionId(), tooltipArgs, tooltip);
		super.addInformation(stack, world, tooltip, flag);
	}

}
