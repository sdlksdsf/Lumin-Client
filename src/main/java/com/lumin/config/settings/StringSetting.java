package com.lumin.config.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.lumin.config.Setting;

public class StringSetting extends Setting<String> {
	private final int maxLength;

	public StringSetting(String name, String description, String defaultValue, int maxLength) {
		super(name, description, defaultValue);
		this.maxLength = maxLength;
	}

	public int getMaxLength() {
		return maxLength;
	}

	@Override
	public void setValue(String newValue) {
		if (newValue == null) {
			return;
		}
		super.setValue(newValue.length() > maxLength ? newValue.substring(0, maxLength) : newValue);
	}

	@Override
	public String displayValue() {
		return getValue();
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(getValue());
	}

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive()) {
			setValue(element.getAsString());
		}
	}
}
