/*
 * Copyright Joe1962
 * https://github.com/Joe1962
 */
package cu.jsoft.j_dbfx.enums;

/**
 *
 * @author joe1962
 */
public enum ComparisonOperators {
	GREATER_THAN(">"), 
	GREATER_OR_EQUAL_TO(">="), 
	EQUAL_TO("="),
	LESSER_OR_EQUAL_TO("<="), 
	LESSER_THAN("<"),
	IS_NULL("IS NULL"), 
	IS_NOT_NULL("IS NOT NULL"),
	LIKE("LIKE"), 
	NOT_LIKE("NOT LIKE");

	private final String symbol;

	ComparisonOperators(String symbol) {
		this.symbol = symbol;
	}

	public String getSymbol() {
		return symbol;
	}

}
