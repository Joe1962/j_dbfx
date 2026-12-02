/*
 * Copyright Joe1962
 * https://github.com/Joe1962
 */
package cu.jsoft.j_dbfx.records;

import cu.jsoft.j_dbfx.interfaces.i_ParamBinder;

/**
 *
 * @author joe1962
 */
public record REC_insertColumn<T>(
	String columnName,
	i_ParamBinder<T> binder
) {}

