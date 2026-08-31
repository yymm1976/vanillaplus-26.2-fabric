package com.vanillaplus.item;

public class SlimeArrowItem extends ModArrowItem {
	public SlimeArrowItem(Properties properties) {
		super(properties);
	}

	@Override
	protected String getArrowType() {
		return "slime";
	}
}
