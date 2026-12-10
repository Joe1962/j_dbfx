/*
 * Copyright Joe1962
 * https://github.com/Joe1962
 */
package cu.jsoft.j_dbfx.exception;

/**
 *
 * @author joe1962
 */
public class TYP_DB_ERROR {
	private String theFile;
	private String theClass;
	private String theMethod;
	private int theLine;

	public TYP_DB_ERROR() {
	}

	public TYP_DB_ERROR(String theFile, String theClass, String theMethod, int theLine) {
		this.theFile = theFile;
		this.theClass = theClass;
		this.theMethod = theMethod;
		this.theLine = theLine;
	}

	public String getTheFile() {
		return theFile;
	}

	public void setTheFile(String theFile) {
		this.theFile = theFile;
	}

	public String getTheClass() {
		return theClass;
	}

	public void setTheClass(String theClass) {
		this.theClass = theClass;
	}

	public String getTheMethod() {
		return theMethod;
	}

	public void setTheMethod(String theMethod) {
		this.theMethod = theMethod;
	}

	public int getTheLine() {
		return theLine;
	}

	public void setTheLine(int theLine) {
		this.theLine = theLine;
	}

}
