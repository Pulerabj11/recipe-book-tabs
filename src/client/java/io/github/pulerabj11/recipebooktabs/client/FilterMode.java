package io.github.pulerabj11.recipebooktabs.client;

public enum FilterMode {
	ALL,
	VANILLA,
	MODDED;

	private static FilterMode current = ALL;

	public static FilterMode getCurrent() {
		return current;
	}

	public static void setCurrent(FilterMode mode) {
		current = mode;
	}

	public static FilterMode cycleCurrent() {
		FilterMode[] values = values();
		current = values[(current.ordinal() + 1) % values.length];
		return current;
	}
}
