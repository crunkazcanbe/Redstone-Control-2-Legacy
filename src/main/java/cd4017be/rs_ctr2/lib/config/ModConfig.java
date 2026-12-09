package cd4017be.rs_ctr2.lib.config;

import java.io.File;
import java.util.ArrayDeque;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

/**Small stand-in for the 1.16 ForgeConfigSpec based configs, backed by a 1.12 {@link Configuration}.
 * Values are read once in {@link #register(String)} (call during pre-init). */
public abstract class ModConfig {

	public enum Type { CLIENT, COMMON, SERVER }

	public static File CONFIG_DIR = new File("config");
	public final Type type;
	private Builder spec;

	protected ModConfig(Type type) {
		this.type = type;
	}

	protected void finish(Builder b) {
		this.spec = b;
	}

	public void register(String name) {
		if (spec == null) return;
		Configuration cfg = new Configuration(new File(CONFIG_DIR, name + "-" + type.name().toLowerCase() + ".cfg"));
		for (ConfigValue<?> v : spec.values) v.load(cfg);
		if (cfg.hasChanged()) cfg.save();
	}

	public static class Builder {
		final java.util.ArrayList<ConfigValue<?>> values = new java.util.ArrayList<>();
		private final ArrayDeque<String> path = new ArrayDeque<>();
		private String comment;

		public Builder push(String name) {
			path.addLast(name);
			return this;
		}

		public Builder pop() {
			path.removeLast();
			return this;
		}

		public Builder comment(String... c) {
			comment = String.join("\n", c);
			return this;
		}

		private String cat() {
			return path.isEmpty() ? "general" : String.join(".", path);
		}

		private <V extends ConfigValue<?>> V add(V v) {
			v.cat = cat();
			v.comment = comment;
			comment = null;
			values.add(v);
			return v;
		}

		public IntValue defineInRange(String name, int def, int min, int max) {
			return add(new IntValue(name, def, min, max));
		}

		public DoubleValue defineInRange(String name, double def, double min, double max) {
			return add(new DoubleValue(name, def, min, max));
		}

		public BooleanValue define(String name, boolean def) {
			return add(new BooleanValue(name, def));
		}
	}

	public static abstract class ConfigValue<T> {
		final String name;
		String cat, comment;
		T value;

		ConfigValue(String name, T def) {
			this.name = name;
			this.value = def;
		}

		public T get() {
			return value;
		}

		abstract void load(Configuration cfg);
	}

	public static class IntValue extends ConfigValue<Integer> {
		final int min, max;
		IntValue(String name, int def, int min, int max) {
			super(name, def);
			this.min = min; this.max = max;
		}
		@Override
		void load(Configuration cfg) {
			Property p = cfg.get(cat, name, value, comment, min, max);
			value = Math.max(min, Math.min(max, p.getInt()));
		}
	}

	public static class DoubleValue extends ConfigValue<Double> {
		final double min, max;
		DoubleValue(String name, double def, double min, double max) {
			super(name, def);
			this.min = min; this.max = max;
		}
		@Override
		void load(Configuration cfg) {
			Property p = cfg.get(cat, name, value, comment, min, max);
			value = Math.max(min, Math.min(max, p.getDouble()));
		}
	}

	public static class BooleanValue extends ConfigValue<Boolean> {
		BooleanValue(String name, boolean def) {
			super(name, def);
		}
		@Override
		void load(Configuration cfg) {
			value = cfg.get(cat, name, value, comment).getBoolean();
		}
	}

}
