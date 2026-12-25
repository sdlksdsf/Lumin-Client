package com.lumin.config.settings;

import java.util.Arrays;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.lumin.config.Setting;

public class EnumSetting<E extends Enum<E>> extends Setting<E> {
	private final E[] values;

	public EnumSetting(String name, String description, E defaultValue) {
		super(name, description, defaultValue);
		this.values = defaultValue.getDeclaringClass().getEnumConstants();
	}

	public E[] getValues() {
		return values;
	}

	public void cycle(int direction) {
		int index = Arrays.asList(values).indexOf(getValue());
		int next = Math.floorMod(index + direction, values.length);
		setValue(values[next]);
	}

	@Override
	public String displayValue() {
		return prettify(getValue().name());
	}

	public static String prettify(String raw) {
		String lower = raw.toLowerCase().replace('_', ' ');
		StringBuilder builder = new StringBuilder(lower.length());
		boolean upper = true;
		for (char c : lower.toCharArray()) {
			builder.append(upper ? Character.toUpperCase(c) : c);
			upper = c == ' ';
		}
		return builder.toString();
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(getValue().name());
	}

	@Override
	public void fromJson(JsonElement element) {
		if (element == null || !element.isJsonPrimitive()) {
			return;
		}
		String name = element.getAsString();
		for (E candidate : values) {
			if (candidate.name().equalsIgnoreCase(name)) {
				setValue(candidate);
				return;
			}
		}
	}
}
