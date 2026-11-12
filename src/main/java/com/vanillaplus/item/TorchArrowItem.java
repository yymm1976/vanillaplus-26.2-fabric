package com.vanillaplus.item;

public class TorchArrowItem extends ModArrowItem {
	public TorchArrowItem(Properties properties) {
		super(properties);
	}

	@Override
	protected String getArrowType() {
		return "torch";
	}
}
