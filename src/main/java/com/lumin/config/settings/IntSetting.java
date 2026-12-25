package com.lumin.config.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.lumin.config.Setting;

public class IntSetting extends Setting<Integer> {
	private final int min;
	private final int max;
	private final String suffix;

	public IntSetting(String name, String description, int defaultValue, int min, int max, String suffix) {
		super(name, description, defaultValue);
		this.min = min;
		this.max = max;
		this.suffix = suffix;
	}

	public int getMin() {
		return min;
	}

	public int getMax() {
		return max;
	}

	public String getSuffix() {
		return suffix;
	}

	@Override
	public void setValue(Integer newValue) {
		super.setValue(Math.max(min, Math.min(max, newValue)));
	}

	public void setFraction(double fraction) {
		double raw = min + (max - min) * Math.max(0.0D, Math.min(1.0D, fraction));
		setValue((int) Math.round(raw));
	}

	public double getFraction() {
		return (double) (getValue() - min) / (double) (max - min);
	}

	@Override
	public String displayValue() {
		return getValue() + suffix;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(getValue());
	}

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive()) {
			setValue(element.getAsInt());
		}
	}
}
