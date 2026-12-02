/*
 * Copyright Joe1962
 * https://github.com/Joe1962
 */
package cu.jsoft.j_dbfx.records;

import cu.jsoft.j_dbfx.interfaces.i_ColumnReader;
import cu.jsoft.j_dbfx.interfaces.i_ColumnSetter;

/**
 *
 * @author joe1962
 */
public record REC_tableStruct<T>(
	String fieldName,
	i_ColumnReader reader,
	i_ColumnSetter<T> setter
) {}

