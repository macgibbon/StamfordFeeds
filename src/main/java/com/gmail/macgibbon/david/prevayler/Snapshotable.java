package com.gmail.macgibbon.david.prevayler;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;

public interface Snapshotable {
    public void snapshot() throws IOException;
    public void close() throws IOException;
    public Object model();
    public File dataDir();
	public void setEvaluator(Object evaluator, Method evaluateMethod);
	public ArrayList<TransactionTuple> getTransactionList() throws IOException, ClassNotFoundException ;
	public void archiveJournals(long fromSequence);
	public void rewriteTransactionList(ArrayList<TransactionTuple>txList, long start) throws Exception;
}
