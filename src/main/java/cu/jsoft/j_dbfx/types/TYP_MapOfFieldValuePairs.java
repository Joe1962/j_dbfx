/*
 * Copyright Joe1962
 * https://github.com/Joe1962
 */
package cu.jsoft.j_dbfx.types;

import java.util.SortedMap;

/**
 *
 * @author joe1962
 */
public class TYP_MapOfFieldValuePairs {
	private SortedMap<Integer, TYP_FieldValuePair> mapParamWhere;

	public TYP_MapOfFieldValuePairs() {
	}

	public TYP_MapOfFieldValuePairs(SortedMap<Integer, TYP_FieldValuePair> paramWhere) {
		this.mapParamWhere = paramWhere;
	}

	public SortedMap<Integer, TYP_FieldValuePair> getMapParamWhere() {
		return mapParamWhere;
	}

	public void setMapParamWhere(SortedMap<Integer, TYP_FieldValuePair> mapParamWhere) {
		this.mapParamWhere = mapParamWhere;
	}

	public void addParamWhere(TYP_FieldValuePair paramWhere) {
		
	}

}
