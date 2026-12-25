package com.lumin.config;

import java.util.Objects;
import java.util.function.BooleanSupplier;

import com.google.gson.JsonElement;

/**
 * A single, serialisable option owned by a {@link com.lumin.core.Module}.
 *
 * <p>Settings are intentionally framework agnostic: they only know how to
 * describe themselves and how to (de)serialise their value to JSON, which keeps
 * the GUI, the config manager and the modules completely decoupled.</p>
 */
public abstract class Setting<T> {
	private final String name;
	private final String description;
	private final T defaultValue;
	private BooleanSupplier visibility = () -> true;
	protected T value;

	protected Setting(String name, String description, T defaultValue) {
		this.name = name;
		this.description = description;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public T getValue() {
		return value;
	}

	public void setValue(T newValue) {
		if (!Objects.equals(value, newValue)) {
			value = newValue;
			onChanged();
		}
	}

	public T getDefaultValue() {
		return defaultValue;
	}

	public void reset() {
		setValue(defaultValue);
	}

	/** Settings can be hidden from the GUI when their parent option is off. */
	public boolean isVisible() {
		return visibility.getAsBoolean();
	}

	public Setting<T> visibleWhen(BooleanSupplier supplier) {
		this.visibility = supplier;
		return this;
	}

	protected void onChanged() {
	}

	/** Human readable value, used by the GUI. */
	public abstract String displayValue();

	public abstract JsonElement toJson();

	public abstract void fromJson(JsonElement element);
}
