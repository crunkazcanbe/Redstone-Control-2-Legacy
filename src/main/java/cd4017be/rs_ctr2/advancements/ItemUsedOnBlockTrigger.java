package cd4017be.rs_ctr2.advancements;

import java.util.*;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;

import cd4017be.rs_ctr2.Main;
import net.minecraft.advancements.ICriterionTrigger;
import net.minecraft.advancements.PlayerAdvancements;
import net.minecraft.advancements.critereon.AbstractCriterionInstance;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**"rs_ctr2:item_used_on_block" {"item": {item predicate}} - 1.12 stand-in for minecraft:item_used_on_block.
 * Fired by items of this mod when used on a block. */
public class ItemUsedOnBlockTrigger implements ICriterionTrigger<ItemUsedOnBlockTrigger.Instance> {

	private static final ResourceLocation ID = Main.rl("item_used_on_block");
	private final Map<PlayerAdvancements, Set<Listener<Instance>>> listeners = new HashMap<>();

	@Override
	public ResourceLocation getId() {
		return ID;
	}

	@Override
	public void addListener(PlayerAdvancements adv, Listener<Instance> l) {
		listeners.computeIfAbsent(adv, k -> new HashSet<>()).add(l);
	}

	@Override
	public void removeListener(PlayerAdvancements adv, Listener<Instance> l) {
		Set<Listener<Instance>> set = listeners.get(adv);
		if (set != null) {
			set.remove(l);
			if (set.isEmpty()) listeners.remove(adv);
		}
	}

	@Override
	public void removeAllListeners(PlayerAdvancements adv) {
		listeners.remove(adv);
	}

	@Override
	public Instance deserializeInstance(JsonObject obj, JsonDeserializationContext ctx) {
		return new Instance(ItemPredicate.deserialize(obj.get("item")));
	}

	public void trigger(EntityPlayerMP player, ItemStack stack) {
		Set<Listener<Instance>> set = listeners.get(player.getAdvancements());
		if (set == null) return;
		for (Listener<Instance> l : new ArrayList<>(set))
			if (l.getCriterionInstance().item.test(stack))
				l.grantCriterion(player.getAdvancements());
	}

	public static class Instance extends AbstractCriterionInstance {
		final ItemPredicate item;

		public Instance(ItemPredicate item) {
			super(ID);
			this.item = item;
		}
	}

}
