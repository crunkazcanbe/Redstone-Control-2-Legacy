package cd4017be.rs_ctr2.lib.container.slot;


import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** @author CD4017BE */
public class SlotArmor extends HidableSlot {

	private final EntityEquipmentSlot type;
	private final InventoryPlayer inv;

	public SlotArmor(InventoryPlayer inv, int index, int x, int y, EntityEquipmentSlot type) {
		super(inv, index, x, y);
		this.type = type;
		this.inv = inv;
		String loc = net.minecraft.item.ItemArmor.EMPTY_SLOT_NAMES.length > 0 ? null : null;
		switch(type) {
		case CHEST: loc = "minecraft:items/empty_armor_slot_chestplate"; break;
		case FEET: loc = "minecraft:items/empty_armor_slot_boots"; break;
		case HEAD: loc = "minecraft:items/empty_armor_slot_helmet"; break;
		case LEGS: loc = "minecraft:items/empty_armor_slot_leggings"; break;
		case OFFHAND: loc = "minecraft:items/empty_armor_slot_shield"; break;
		default: return;
		}
		setBackgroundName(loc);
	}

	@Override
	public int getSlotStackLimit() {
		return type == EntityEquipmentSlot.OFFHAND ? 64 : 1;
	}

	@Override
	public boolean isItemValid(ItemStack stack) {
		return super.isItemValid(stack) && (
			type == EntityEquipmentSlot.OFFHAND
			|| stack.getItem().isValidArmor(stack, type, inv.player)
		);
	}

	@Override
	public boolean canTakeStack(EntityPlayer player) {
		ItemStack stack = this.getStack();
		return super.canTakeStack(player) && (
			type == EntityEquipmentSlot.OFFHAND
			|| stack.isEmpty() || player.isCreative()
			|| !EnchantmentHelper.hasBindingCurse(stack)
		);
	}

}
