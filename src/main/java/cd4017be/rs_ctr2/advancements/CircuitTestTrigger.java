package cd4017be.rs_ctr2.advancements;

import java.util.*;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;

import cd4017be.rs_ctr2.Main;
import net.minecraft.advancements.ICriterionTrigger;
import net.minecraft.advancements.PlayerAdvancements;
import net.minecraft.advancements.critereon.AbstractCriterionInstance;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;

/**Advancement trigger "rs_ctr2:circuit_test" {"test": "rs_ctr2:and"} fired by the Redstone Research Lab.
 * @author CD4017BE (1.12 port) */
public class CircuitTestTrigger implements ICriterionTrigger<CircuitTestTrigger.Instance> {

	private static final ResourceLocation ID = Main.rl("circuit_test");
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
		return new Instance(obj.has("test") ? new ResourceLocation(JsonUtils.getString(obj, "test")) : null);
	}

	public void trigger(EntityPlayerMP player, ResourceLocation test) {
		Set<Listener<Instance>> set = listeners.get(player.getAdvancements());
		if (set == null) return;
		for (Listener<Instance> l : new ArrayList<>(set))
			if (l.getCriterionInstance().matches(test))
				l.grantCriterion(player.getAdvancements());
	}

	/**@return tests that the player still needs to pass for an advancement */
	public Set<ResourceLocation> getActive(EntityPlayerMP player) {
		Set<Listener<Instance>> set = listeners.get(player.getAdvancements());
		if (set == null) return null;
		Set<ResourceLocation> res = new HashSet<>();
		for (Listener<Instance> l : set) res.add(l.getCriterionInstance().test);
		return res;
	}

	public static class Instance extends AbstractCriterionInstance {

		public final ResourceLocation test;

		public Instance(ResourceLocation test) {
			super(ID);
			this.test = test;
		}

		public boolean matches(ResourceLocation test) {
			return this.test == null || this.test.equals(test);
		}

	}

}
