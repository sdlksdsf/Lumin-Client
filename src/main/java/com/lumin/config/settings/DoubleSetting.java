package com.lumin.config.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.lumin.config.Setting;

public class DoubleSetting extends Setting<Double> {
	private final double min;
	private final double max;
	private final double step;
	private final String suffix;

	public DoubleSetting(String name, String description, double defaultValue, double min, double max, double step, String suffix) {
		super(name, description, defaultValue);
		this.min = min;
		this.max = max;
		this.step = step;
		this.suffix = suffix;
	}

	public double getMin() {
		return min;
	}

	public double getMax() {
		return max;
	}

	public double getStep() {
		return step;
	}

	public String getSuffix() {
		return suffix;
	}

	@Override
	public void setValue(Double newValue) {
		super.setValue(clamp(newValue));
	}

	public void setFraction(double fraction) {
		double raw = min + (max - min) * Math.max(0.0D, Math.min(1.0D, fraction));
		setValue(roundToStep(raw));
	}

	public double getFraction() {
		return (getValue() - min) / (max - min);
	}

	public double clamp(double raw) {
		return Math.max(min, Math.min(max, roundToStep(raw)));
	}

	private double roundToStep(double raw) {
		if (step <= 0.0D) {
			return raw;
		}
		return Math.round(raw / step) * step;
	}

	@Override
	public String displayValue() {
		String text = step >= 1.0D
				? String.format("%.0f", getValue())
				: String.format("%.2f", getValue());
		return text + suffix;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(getValue());
	}

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive()) {
			setValue(element.getAsDouble());
		}
	}
}
