package com.gmail.macgibbon.david.prevayler;
import java.io.Serializable;
import java.util.Arrays;

public class Transaction implements Serializable {

	protected Transaction() {
	}

	private static final long serialVersionUID = 1L;
	
	public String name;
	public Object[] args;
	
	public Transaction(String name, Object[] args) {
		super();
		this.name = name;
		this.args = args;
	}

	@Override
	public int hashCode() {
		return name.hashCode() + Arrays.deepHashCode(args);
	}

	@Override
	public boolean equals(Object obj) {
		if (obj instanceof Transaction) {
			Transaction that = (Transaction) obj;
			return this.name.equals(that.name) && Arrays.deepEquals(this.args,that.args);
		}
		else
			return false;
	}

}
