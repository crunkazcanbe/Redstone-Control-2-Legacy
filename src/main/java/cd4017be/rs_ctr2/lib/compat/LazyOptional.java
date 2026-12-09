package cd4017be.rs_ctr2.lib.compat;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;

/**Minimal stand-in for the 1.16 LazyOptional (no invalidation listeners in 1.12). */
public final class LazyOptional<T> {

	private static final LazyOptional<?> EMPTY = new LazyOptional<>(null);
	private final Supplier<T> supplier;
	private T value;
	private boolean resolved;

	private LazyOptional(Supplier<T> supplier) {
		this.supplier = supplier;
	}

	public static <T> LazyOptional<T> of(Supplier<T> s) {
		return s == null ? empty() : new LazyOptional<>(s);
	}

	@SuppressWarnings("unchecked")
	public static <T> LazyOptional<T> empty() {
		return (LazyOptional<T>)EMPTY;
	}

	/**1.12: query a capability of a TileEntity */
	public static <T> LazyOptional<T> of(@Nullable TileEntity te, Capability<T> cap, @Nullable EnumFacing side) {
		if (te == null || cap == null || !te.hasCapability(cap, side)) return empty();
		T t = te.getCapability(cap, side);
		return t == null ? empty() : of(() -> t);
	}

	private T get() {
		if (!resolved) {
			resolved = true;
			value = supplier == null ? null : supplier.get();
		}
		return value;
	}

	public boolean isPresent() {
		return get() != null;
	}

	public void ifPresent(Consumer<? super T> c) {
		T t = get();
		if (t != null) c.accept(t);
	}

	public T orElse(T other) {
		T t = get();
		return t != null ? t : other;
	}

	public <U> Optional<U> map(Function<? super T, ? extends U> f) {
		T t = get();
		return t == null ? Optional.empty() : Optional.ofNullable(f.apply(t));
	}

	public Optional<T> resolve() {
		return Optional.ofNullable(get());
	}

	@SuppressWarnings("unchecked")
	public <X> LazyOptional<X> cast() {
		return (LazyOptional<X>)this;
	}

	public void addListener(Consumer<LazyOptional<T>> l) {}

	public void invalidate() {}

}
