/*
 * Copyright Joe1962
 * https://github.com/Joe1962
 */
package cu.jsoft.j_dbfx.enums;

import java.util.Locale;

/**
 *
 * @author joe1962
 */
public enum OrderByOperators {
	ASC("ASC"), 
	DESC("DESC"), 
	DEFAULT("");

	private final String symbol;

	OrderByOperators(String symbol) {
		this.symbol = symbol;
	}

	public String getSymbol() {
		return symbol;
	}

	/**
	 * Look up an OrderByOperator by its constant name (case-insensitive), e.g.
	 * {@code fromName("asc")}.
	 * @param raw
	 * @return 
	 */
	public static OrderByOperators fromName(String raw) {
		if (raw == null || raw.isBlank()) {
			throw new IllegalArgumentException("HTTP status name must not be null or blank");
		}
		try {
			return OrderByOperators.valueOf(raw.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException ex) {
			throw new IllegalArgumentException("Unknown HTTP status name: " + raw, ex);
		}
	}

}
