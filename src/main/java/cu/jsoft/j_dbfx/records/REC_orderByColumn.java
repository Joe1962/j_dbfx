/*
 * Copyright Joe1962
 * https://github.com/Joe1962
 */
package cu.jsoft.j_dbfx.records;

import cu.jsoft.j_dbfx.enums.OrderByOperators;

/**
 *
 * @author joe1962
 */
public record REC_orderByColumn(
	String columnName,
	OrderByOperators obOp
) {}
