/*
 * Copyright Joe1962
 * https://github.com/Joe1962
 */
package cu.jsoft.j_dbfx.interfaces;

import java.sql.SQLException;

/**
 *
 * @author joe1962
 */
@FunctionalInterface
public interface i_ColumnReader {
    Object read(String column) throws SQLException;
}

