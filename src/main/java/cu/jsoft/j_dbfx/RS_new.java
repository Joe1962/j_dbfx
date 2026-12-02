/*
 * Copyright Joe1962
 * https://github.com/Joe1962
 */
package cu.jsoft.j_dbfx;

import cu.jsoft.j_dbfx.records.REC_tableStruct;
import cu.jsoft.j_dbfx.records.REC_insertColumn;
import cu.jsoft.j_dbfx.global.FLAGS;
import cu.jsoft.j_dbfx.types.TYP_FieldValuePair;
import static cu.jsoft.j_utilsfx.utils.SUB_UtilsNotifications.echoClassMethodComment;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Result set abstracto: envuelve un {@link ResultSet} JDBC y expone
 * conversiones seguras (nulos, dinero, fechas ISO) para construir las formas
 * canónicas del contrato. Cada recurso extiende esta clase e implementa
 * {@link #getCurrent()}.
 *
 * @author joe1962
 * @param <T>
 */
public abstract class RS_new<T> {
	protected Class logClass;
	protected String logClassDesc;
	private Connection MyConn;
	private String dbSchema;
	public String dbTableFull;
	private String dbTableName;
	private String dbCountField;
	public ResultSet RST;
	private static final DateTimeFormatter ISO_UTC = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSXXX").withZone(ZoneOffset.UTC);
	private String sqlAllFieldsSelect;
	private String sqlAllFieldsSelectJoins;
	private String sqlAppendTail;
	protected HashMap<Integer, REC_tableStruct<T>> tableMap = new HashMap<>();
	protected List<REC_insertColumn<T>> insertColumns = new ArrayList<>();

	// Unique-only columns that may appear in a WHERE clause.
	// Empty by default → updateRowNew() refuses to run until the subclass declares them.
	protected Set<String> uniqueWhereColumns = Set.of();



	protected abstract T newTuple();						// factory for the empty POJO
	protected abstract void fillMap();
	protected abstract void fillInsertColumns();		// Subclass declares its INSERT columns here
	protected abstract void fillWhereColumns();		// Subclasses override to declare their unique key columns.



	protected void fillup() {
		fillMap();
		fillInsertColumns();
		fillWhereColumns();
		}

	/**
	 * Quotes a single SQL identifier for PostgreSQL (handles embedded quotes).
	 * @param identifier
	 * @return 
	 */
	protected static String q(String identifier) {
		return "\"" + identifier.replace("\"", "\"\"") + "\"";
	}

	/**
	 * Quotes a possibly-qualified name like admin.users → "admin"."users".
	 * @param fullName
	 * @return 
	 */
	protected static String qTable(String fullName) {
		StringBuilder sb = new StringBuilder();
		for (String part : fullName.split("\\.")) {
			if (sb.length() > 0) {
				sb.append('.');
			}
			sb.append(q(part));
		}
		return sb.toString();
	}

	// Build the INSERT tail automatically from insertColumns
	protected String buildInsertTail() {
		if (insertColumns.isEmpty()) {
			return " DEFAULT VALUES";
	}
		StringBuilder sb = new StringBuilder(" (");
		for (int i = 0; i < insertColumns.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			// In buildInsertTail / updateRowNew, force lowercase before quoting:
			sb.append(q(insertColumns.get(i).columnName().toLowerCase(Locale.ROOT)));			// ← quoted
		}
		sb.append(") VALUES (");
		for (int i = 0; i < insertColumns.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append('?');
		}
		sb.append(")");
		return sb.toString();
	}

	protected void bindInsertParams(T row, PreparedStatement pstmt) throws SQLException {
		int n = 1;
		for (REC_insertColumn<T> col : insertColumns) {
			col.binder().bind(pstmt, n++, row);
		}
	}

	private String buildSelectClause(SortedMap<Integer, String> paramFields) {
		// NOTES: In the calling method, insert consecutive Integer keys from 1 to last in the SortedMap.
		// NOTES: The fieldnames will be added to the SQL 'SELECT' in the key order.

		if (paramFields == null) {
			return "";
		}

		if (paramFields.isEmpty()) {
			return "";
		}

		StringBuilder sbSQL = new StringBuilder("SELECT ");

		for (Map.Entry<Integer, String> entry : paramFields.entrySet()) {
			Integer key = entry.getKey();
			String value = entry.getValue();
			
			sbSQL.append(value);

			if (key < paramFields.lastKey()) {
				sbSQL.append(", ");
			}
		}

		return sbSQL.toString();
	}

	private String buildWhereClause(SortedMap<Integer, TYP_FieldValuePair> paramWhere) {
		// NOTES: In the calling method, insert consecutive Integer keys from 1 to last in the SortedMap.
		// NOTES: The fieldname/fieldvalue pairs will be added to the SQL 'WHERE' in the key order.

		if (paramWhere == null) {
			return "";
		}

		if (paramWhere.isEmpty()) {
			return "";
		}

		StringBuilder sbSQL = new StringBuilder(" WHERE ");

		for (Map.Entry<Integer, TYP_FieldValuePair> entry : paramWhere.entrySet()) {
			Integer key = entry.getKey();
			TYP_FieldValuePair value = entry.getValue();
			
			sbSQL.append(value.getFieldName());
			sbSQL.append(" = ");
			Object temp = value.getFieldValue();
			if (temp instanceof UUID || temp instanceof String || temp instanceof java.sql.Date) {
				sbSQL.append("'");
				sbSQL.append(value.getFieldValue());
				sbSQL.append("'");
			} else {
				sbSQL.append(value.getFieldValue());
			}

			if (key < paramWhere.lastKey()) {
				sbSQL.append(" AND ");
			}
		}

		return sbSQL.toString();
	}

	private String buildOrderByClause(SortedMap<Integer, String> paramOrderBy) {
		// NOTES: In the calling method, insert consecutive Integer keys from 1 to last in the SortedMap.
		// NOTES: The fieldnames will be added to the SQL 'ORDER BY' in the key order.

		if (paramOrderBy == null) {
			return "";
		}

		if (paramOrderBy.isEmpty()) {
			return "";
		}

		StringBuilder sbSQL = new StringBuilder(" ORDER BY ");

		for (Map.Entry<Integer, String> entry : paramOrderBy.entrySet()) {
			Integer key = entry.getKey();
			String value = entry.getValue();
			
			sbSQL.append(value);

			if (key < paramOrderBy.lastKey()) {
				sbSQL.append(", ");
			}
		}

		return sbSQL.toString();
	}

	public T getCurrentNew() throws SQLException {
		// TODO: Only for legacy classes, please remember to migrate them and remove this...!!!
		if (tableMap.isEmpty()) {
			return null;			// TODO: Better to throw a custom exception...???
		}

		if (getRST() == null || getRST().getRow() <= 0) {
			return null;
		}

		T tuple = newTuple();

		for (REC_tableStruct<T> ts : tableMap.values()) {
			Object value = ts.reader().read(ts.fieldName());
			ts.setter().set(tuple, value);
		}

		return tuple;
	}

	public int appendRowNew(T MyRow) throws SQLException {
		PreparedStatement pstmt = appendRowHelperNew(MyRow, false);
		return pstmt.executeUpdate();
	}

	public T appendRowReturningNew(T MyRow) throws SQLException {
		if (tableMap.isEmpty()) {
			return null;			// TODO: Better to throw a custom exception...???
		}

		PreparedStatement pstmt = appendRowHelperNew(MyRow, true);
		setRST(pstmt.executeQuery());
		if (getRST() == null) {
			return null;
		}
		return getRST().first() ? getCurrentNew() : null;  // ← was getCurrent()
	}

	public PreparedStatement appendRowHelperNew(T MyRow, boolean Returning) throws SQLException {
		StringBuilder SQL = new StringBuilder("INSERT INTO ");
		SQL.append(qTable(getDbTableFull()));                        // ← quoted
		SQL.append(buildInsertTail());
		if (Returning) {
			SQL.append(" RETURNING *");   // * needs no quoting
		}

		PreparedStatement pstmt = MyConn.prepareStatement(
			SQL.toString(),
			ResultSet.TYPE_SCROLL_INSENSITIVE,
			ResultSet.CONCUR_UPDATABLE);
		bindInsertParams(MyRow, pstmt);
		return pstmt;
	}

	public int updateRowNew(T MyRow, TYP_FieldValuePair paramWhere) throws SQLException {
		if (tableMap.isEmpty()) {
			return 0;			// TODO: Better to throw a custom exception...???
		}

		String whereCol = paramWhere.getFieldName();

		// Safety net: WHERE column must be a real column of this table
		boolean known = tableMap.values().stream()
			.anyMatch(ts -> ts.fieldName().equals(whereCol));
		if (!known) {
			throw new IllegalArgumentException(
				getClass().getSimpleName() + ".updateRowNew: unknown WHERE column '" + whereCol + "'");
		}

		// NEW: the class must declare which columns are safe to WHERE on
		if (uniqueWhereColumns.isEmpty()) {
			throw new IllegalStateException(
				getClass().getSimpleName() + ".updateRowNew: fillWhereColumns() not populated — "
				+ "WHERE must be restricted to unique columns to avoid multi-row updates");
		}
		if (!uniqueWhereColumns.contains(whereCol)) {
			throw new IllegalArgumentException(
				getClass().getSimpleName() + ".updateRowNew: WHERE column '" + whereCol
				+ "' is not allowed; permitted: " + uniqueWhereColumns);
		}

		if (insertColumns.isEmpty()) {
			throw new IllegalStateException(
				getClass().getSimpleName() + ".updateRowNew: fillInsertColumns() populated no columns");
		}

		StringBuilder SQL = new StringBuilder("UPDATE ");
		SQL.append(qTable(getDbTableFull()));                        // ← quoted
		SQL.append(" SET ");
		for (int i = 0; i < insertColumns.size(); i++) {
			if (i > 0) {
				SQL.append(", ");
			}
			SQL.append(q(insertColumns.get(i).columnName())).append("=?");  // ← quoted
		}
		SQL.append(" WHERE ").append(q(whereCol)).append("=?");      // ← quoted

		int count;
		try (PreparedStatement pstmt = MyConn.prepareStatement(SQL.toString())) {
			int n = 1;
			for (REC_insertColumn<T> col : insertColumns) {   // ← fixed
				col.binder().bind(pstmt, n++, MyRow);
			}
			pstmt.setObject(n, paramWhere.getFieldValue());

			count = pstmt.executeUpdate();
		}
		if (FLAGS.isDEBUG()) {
			System.out.println("Updated " + count + " records...");
		}
		return count;
	}

	public void selectAll(SortedMap<Integer, TYP_FieldValuePair> paramWhere, SortedMap<Integer, String> paramOrderBy) throws SQLException {
		StringBuilder SQL = new StringBuilder(getSqlAllFieldsSelect());
		SQL.append(getDbTableFull());
		SQL.append(getSqlAllFieldsSelectJoins());

		selectSQL(SQL.toString(), paramWhere, paramOrderBy);
	}

	public void selectFields(SortedMap<Integer, TYP_FieldValuePair> paramFields, SortedMap<Integer, TYP_FieldValuePair> paramWhere, SortedMap<Integer, String> paramOrderBy) {
	}

	public void selectKeysetPaginated(String start, int limit, String orderField, boolean orderASC) throws SQLException {
		StringBuilder SQL = new StringBuilder(getSqlAllFieldsSelect());
		SQL.append(getDbTableFull());
		if (!start.isBlank()) {
			SQL.append(" WHERE ");
			if (orderField.equals("uuid")) {
				SQL.append("uuid > ");
			} else if (orderField.equals("nick")) {
				SQL.append("nick = ");
			}
			SQL.append("'");
			SQL.append(start);
			SQL.append("'");
		}
		SQL.append(" ORDER BY ");
		SQL.append(orderField);
		if (orderASC) {
			SQL.append(" ASC ");
		} else {
			SQL.append(" DESC ");
		}
		SQL.append("LIMIT ");
		SQL.append(String.valueOf(limit));
		SQL.append(";");

		selectSQL(SQL.toString());
	}

	public boolean SelectByUUID(UUID uuid) throws SQLException {
		StringBuilder SQL = new StringBuilder(getSqlAllFieldsSelect());
		SQL.append(getDbTableFull());

		SortedMap<Integer, TYP_FieldValuePair> whereMap = new TreeMap<>();
		whereMap.put(1, new TYP_FieldValuePair("uuid", uuid));

		return selectSQL(SQL.toString(), whereMap, null);
	}

	public boolean SelectByNick(String nick) throws SQLException {
		StringBuilder SQL = new StringBuilder(getSqlAllFieldsSelect());
		SQL.append(getDbTableFull());

		SortedMap<Integer, TYP_FieldValuePair> whereMap = new TreeMap<>();
		whereMap.put(1, new TYP_FieldValuePair("nick", nick));

		return selectSQL(SQL.toString(), whereMap, null);
	}

	public boolean SelectByOtherField(String OtherFieldName, Object otherFieldValue, SortedMap<Integer, String> paramOrderBy) throws SQLException {
		StringBuilder SQL = new StringBuilder(getSqlAllFieldsSelect());
		SQL.append(getDbTableFull());

		SortedMap<Integer, TYP_FieldValuePair> whereMap = new TreeMap<>();
		whereMap.put(1, new TYP_FieldValuePair(OtherFieldName, otherFieldValue));

		return selectSQL(SQL.toString(), whereMap, paramOrderBy);
	}

	/**
	 * NOTES: In the calling method, insert consecutive Integer keys from 1 to
	 * last in the SortedMap. NOTES: The fieldname/fieldvalue pairs will be added
	 * to the SQL 'WHERE' in the key order.
	 *
	 * @param paramWhere
	 * @return count of updated rows.
	 * @throws java.sql.SQLException
	 */
	public int delRows(SortedMap<Integer, TYP_FieldValuePair> paramWhere) throws SQLException {
		// NOTES: In the calling method, insert consecutive Integer keys from 1 to last in the SortedMap.
		// NOTES: The fieldname/fieldvalue pairs will be added to the SQL 'WHERE' in the key order.

		StringBuilder SQL = new StringBuilder("DELETE FROM  ");
		SQL.append(getDbTableFull());
		SQL.append(buildWhereClause(paramWhere));

		int deletedCount = sqlExecUpdate(SQL.toString());

		if (FLAGS.isDEBUG()) {
			System.out.println("Deleted " + deletedCount + " records...");
		}

		return deletedCount;
	}

	public int Count() throws SQLException {
		String SQL = "SELECT COUNT(" + dbCountField + ") FROM " + dbTableFull + ";";
		ResultSet rs = sqlExecQuery(SQL);

		while (rs.next()) {
			return rs.getInt(1);
		}
		return -1;
	}

	public Boolean isBoolFieldByOtherField(String boolFieldName, String OtherFieldName, Object otherFieldValue) throws SQLException {
		// TODO: Add paramWhere, paramOrderBy handling...
		StringBuilder SQL = new StringBuilder("SELECT ");
		SQL.append(boolFieldName);
		SQL.append(" FROM ");
		SQL.append(getDbTableFull());

		SortedMap<Integer, TYP_FieldValuePair> whereMap = new TreeMap<>();
		whereMap.put(1, new TYP_FieldValuePair(OtherFieldName, otherFieldValue));

		if (selectSQL(SQL.toString(), whereMap, null)) {
			return getRST().getBoolean(boolFieldName);
		} else {
			return null;
		}
	}

	private boolean selectSQL(String SQL) throws SQLException {
		RST = sqlExecQuery(SQL);

		return RST.first();
	}

	private boolean selectSQL(String SQL, SortedMap<Integer, TYP_FieldValuePair> paramWhere, SortedMap<Integer, String> paramOrderBy) throws SQLException {
		String fullSQL = SQL + buildWhereClause(paramWhere) + buildOrderByClause(paramOrderBy);
		RST = sqlExecQuery(fullSQL);

		return RST.first();
	}

	private ResultSet sqlExecQuery(String SQL) throws SQLException {
		PreparedStatement pstmt = MyConn.prepareStatement(SQL, ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_UPDATABLE);
		RST = pstmt.executeQuery();
		RST.first();

		if (FLAGS.isDEBUG()) {
			// TODO: Is there any difference (like including the parameters)...???
			//System.out.println(pstmt.toString());
			System.out.println(RST.getStatement().toString());
		}
		
		return RST;
	}

	private int sqlExecUpdate(String SQL) throws SQLException {
		int retInt;

		try (PreparedStatement pstmt = MyConn.prepareStatement(SQL)) {

			retInt = pstmt.executeUpdate();

			if (FLAGS.isDEBUG()) {
				System.out.println(pstmt.toString());
			}
		}

		return retInt;
	}

	private Object sqlExec(String SQL) throws SQLException {
		Statement stmt = MyConn.createStatement();
		boolean retBool = stmt.execute(SQL);

		if (FLAGS.isDEBUG()) {
			System.out.println(stmt.toString());
		}

		if (retBool) {
			return stmt.getResultSet();			// TODO: execute permits a result of more than 1 ResultSet (getMoreResults())...!!!
		} else {
			return stmt.getUpdateCount();
		}
	}

	/**
	 * NOTE: Requires safetyNet parameter == "Danger Will Robinson!".
	 * 
	 * @param safetyNet
	 * @return 
	 * @throws SQLException
	 */
	public boolean doTruncateTable(String safetyNet) throws SQLException {
		// Truncate DB table, probably postgreSQL-specific...
		if (!safetyNet.equals("Danger Will Robinson!")) {
			return false;
		}

		StringBuilder SQL = new StringBuilder("TRUNCATE ");
		SQL.append(dbTableFull);
		SQL.append(" RESTART IDENTITY CASCADE");

		sqlExec(SQL.toString());
		return true;
	}



	// Custom exception for deprecated methods under migration:
	private UnsupportedOperationException deprecated(String method) {
		return new UnsupportedOperationException(logClassDesc + "." + method + " is deprecated.");
	}

	@Deprecated(forRemoval = true)
	public int modSQL(String SQL, HashMap<Integer, Object> fv) throws SQLException {
		int retInt;

		try (PreparedStatement pstmt = MyConn.prepareStatement(SQL)) {

			for (Map.Entry<Integer, Object> entry : fv.entrySet()) {
				pstmt.setObject(entry.getKey(), entry.getValue());
			}

			retInt = pstmt.executeUpdate();

			if (FLAGS.isDEBUG()) {
				System.out.println(pstmt.toString());
			}
		}

		return retInt;
	}

	@Deprecated(forRemoval = true)
	protected String prepSQL(String SQL, String OrderByString) {
		if (!OrderByString.isBlank()) {
			return SQL + " " + OrderByString + ";";
		} else {
			return SQL;
		}
	}



	/**
	 * Número de fila actual (1-based) o 0 si no hay cursor posicionado.
	 *
	 * @return fila actual.
	 * @throws SQLException si falla la consulta.
	 */
	public int getRow() throws SQLException {
		return RST.getRow();
	}

	/**
	 * Mueve el cursor a la primera fila.
	 *
	 * @return true si hay fila.
	 * @throws SQLException si falla la navegación.
	 */
	public boolean goFirst() throws SQLException {
		if (RST == null) {
			return false;
		}

		return RST.first();
	}

	/**
	 * Mueve el cursor a la última fila.
	 *
	 * @return true si hay fila.
	 * @throws SQLException si falla la navegación.
	 */
	public boolean goLast() throws SQLException {
		if (RST == null) {
			return false;
		}

		return RST.last();
	}

	/**
	 * Avanza a la fila anterior.
	 *
	 * @return true si hay fila disponible.
	 * @throws SQLException si falla la navegación.
	 */
	public boolean goPrev() throws SQLException {
		if (RST == null) {
			return false;
		}

		return RST.previous();
	}

	/**
	 * Avanza a la siguiente fila.
	 *
	 * @return true si hay fila disponible.
	 * @throws SQLException si falla la navegación.
	 */
	public boolean goNext() throws SQLException {
		if (RST == null) {
			return false;
		}
		return RST.next();
	}



	public Boolean[] getJDBCBooleanArraySafe(ResultSet RST, String columnName) throws SQLException {
		if (RST == null || columnName == null) {
			return null;
		}

		Object arrayObj = RST.getObject(columnName);
		return (arrayObj instanceof java.sql.Array) ? (Boolean[]) ((java.sql.Array) arrayObj).getArray() : null;
	}

	/**
	 * Lee un UUID o null.
	 * @param column
	 * @return 
	 * @throws java.sql.SQLException 
	 */
	protected UUID uuid(String column) throws SQLException {
		Object value = RST.getObject(column);
		return value == null ? null : (UUID) value;
	}

	/**
	 * Lee un string o null.
	 * @param column
	 * @return 
	 * @throws java.sql.SQLException 
	 */
	protected String str(String column) throws SQLException {
		String value = RST.getString(column);
		return RST.wasNull() ? null : value;
	}

	/**
	 * Lee un Timestamp tal cual (para asignar a campos Timestamp del POJO).
	 * @param column
	 * @return 
	 * @throws java.sql.SQLException 
	 */
	protected Timestamp timestamp(String column) throws SQLException {
		return RST.getTimestamp(column);
	}

	/**
	 * Lee un Long o null.
	 * @param column
	 * @return 
	 * @throws java.sql.SQLException 
	 */
	protected Long lng(String column) throws SQLException {
		long value = RST.getLong(column);
		return RST.wasNull() ? null : value;
	}

	/**
	 * Lee un Integer o null.
	 * @param column
	 * @return 
	 * @throws java.sql.SQLException 
	 */
	protected Integer integer(String column) throws SQLException {
		int value = RST.getInt(column);
		return RST.wasNull() ? null : value;
	}

	/**
	 * Lee un Double o null.
	 * @param column
	 * @return 
	 * @throws java.sql.SQLException 
	 */
	protected Double dbl(String column) throws SQLException {
		double value = RST.getDouble(column);
		return RST.wasNull() ? null : value;
	}

	/**
	 * Lee un BigDecimal o null.
	 * @param column
	 * @return 
	 * @throws java.sql.SQLException 
	 */
	protected BigDecimal big(String column) throws SQLException {
		BigDecimal value = RST.getBigDecimal(column);
		return RST.wasNull() ? null : value;
	}

	/**
	 * Lee un BigDecimal y lo formatea como dinero/cantidad con 2 decimales.
	 * @param column
	 * @return 
	 * @throws java.sql.SQLException 
	 */
	protected String money(String column) throws SQLException {
		return toMoney(big(column));
	}

	/**
	 * Lee un Timestamp y lo devuelve en ISO-8601 con zona UTC.
	 * @param column
	 * @return 
	 * @throws java.sql.SQLException 
	 */
	protected String ts(String column) throws SQLException {
		Timestamp value = RST.getTimestamp(column);
		if (value == null) {
			return null;
		}
		return toIso(value);
	}

	/**
	 * Lee un Boolean o null.
	 * @param column
	 * @return 
	 * @throws java.sql.SQLException 
	 */
	protected Boolean bool(String column) throws SQLException {
		boolean value = RST.getBoolean(column);
		return RST.wasNull() ? null : value;
	}

	/**
	 * Convierte una fecha a ISO-8601 con zona UTC
	 * ({@code 2026-08-03T12:00:00.000+00:00}).
	 *
	 * @param date fecha a convertir.
	 * @return cadena ISO-8601.
	 */
	public static String toIso(Date date) {
		if (date == null) {
			return null;
		}
		return ISO_UTC.format(date.toInstant());
	}

	/**
	 * Convierte un {@link OffsetDateTime} a la misma forma ISO-8601.
	 *
	 * @param odt fecha a convertir.
	 * @return cadena ISO-8601 o null.
	 */
	public static String toIso(OffsetDateTime odt) {
		if (odt == null) {
			return null;
		}
		return ISO_UTC.format(odt);
	}

	/**
	 * Formatea un {@link BigDecimal} como cadena con 2 decimales fijos
	 * (convención del contrato para importes, superficies y cantidades).
	 *
	 * @param value valor a formatear.
	 * @return cadena {@code "%.2f"} o null.
	 */
	public static String toMoney(BigDecimal value) {
		if (value == null) {
			return null;
		}
		return String.format(java.util.Locale.ROOT, "%.2f", value);
	}



	public Connection getMyConn() {
		return MyConn;
	}

	public void setMyConn(Connection MyConn) {
		this.MyConn = MyConn;
	}

	public String getDbSchema() {
		return dbSchema;
	}

	public void setDbSchema(String dbSchema) {
		this.dbSchema = dbSchema;
	}

	public String getDbTableFull() {
		return dbTableFull;
	}

	public void setDbTableFull(String dbTableFull) {
		this.dbTableFull = dbTableFull;
	}

	public String getDbTableName() {
		return dbTableName;
	}

	public void setDbTableName(String dbTableName) {
		this.dbTableName = dbTableName;
	}

	public String getDbCountField() {
		return dbCountField;
	}

	public void setDbCountField(String dbCountField) {
		this.dbCountField = dbCountField;
	}

	public ResultSet getRST() {
		return RST;
	}

	public void setRST(ResultSet RST) {
		this.RST = RST;
	}

	public String getSqlAllFieldsSelect() {
		return sqlAllFieldsSelect;
	}

	public void setSqlAllFieldsSelect(String sqlAllFieldsSelect) {
		this.sqlAllFieldsSelect = sqlAllFieldsSelect;
	}

	public String getSqlAllFieldsSelectJoins() {
		return sqlAllFieldsSelectJoins;
	}

	public void setSqlAllFieldsSelectJoins(String sqlAllFieldsSelectJoins) {
		this.sqlAllFieldsSelectJoins = sqlAllFieldsSelectJoins;
	}

	public String getSqlAppendTail() {
		return sqlAppendTail;
	}

	public void setSqlAppendTail(String sqlAppendTail) {
		this.sqlAppendTail = sqlAppendTail;
	}

}
