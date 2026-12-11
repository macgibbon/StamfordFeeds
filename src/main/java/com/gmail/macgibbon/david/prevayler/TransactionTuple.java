package com.gmail.macgibbon.david.prevayler;

import java.io.Serializable;

public class TransactionTuple implements Serializable {

	/**
     * 
     */
    private static final long serialVersionUID = 1L;
    @Override
	public String toString() {
		return "" + position + " " + tx.name + " ";
	}
	public TransactionTuple(long position, Transaction tx) {
		this.position = position;
		this.tx = tx;
	}

	public long position;
	public Transaction tx;
}
