package com.vanillaplus.item;

public class WindBurstArrowItem extends ModArrowItem {
	public WindBurstArrowItem(Properties properties) {
		super(properties);
	}

	@Override
	protected String getArrowType() {
		return "wind_burst";
	}
}
