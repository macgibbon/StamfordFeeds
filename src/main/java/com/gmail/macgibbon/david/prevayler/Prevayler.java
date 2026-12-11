package com.gmail.macgibbon.david.prevayler;

import static com.gmail.macgibbon.david.prevayler.Configuration.*;

import java.io.EOFException;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.ObjectInput;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.logging.Level;
import java.util.logging.Logger;

@SuppressWarnings("unchecked")
public class Prevayler implements InvocationHandler, Snapshotable {

	protected final Lock readLock;
	protected final Lock writeLock;
	protected final Lock trialLock;
	protected Object model;
	protected final Journaler journaler;
	protected long sequence = -1;
	protected final Snapshotter snapshotter;
	protected final Atomicity atomicity;
	protected Object trialModel;
	protected File dataDir;
	protected Isolation isolation;
	private Object evaluator;
	private Method evaluateMethod;

	public Prevayler(Object originalModel, File dataDir, Journaler journaler, Snapshotter snapshotter,
			Isolation isolation, Atomicity atomicity) throws Exception {
		this.journaler = journaler;
		this.snapshotter = snapshotter;
		this.atomicity = atomicity;
		this.dataDir = dataDir;
		this.isolation = isolation;
		if (isolation.equals(Isolation.Loose)) {
			ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock(true);
			readLock = rwLock.readLock();
			writeLock = rwLock.writeLock();
		} else {
			ReentrantLock lock = new ReentrantLock();
			readLock = lock;
			writeLock = lock;
		}
		trialLock = new ReentrantLock();
		if (!(dataDir.exists()))
			dataDir.mkdirs();
		loadModel(originalModel, journaler, snapshotter);
	}

	public void loadModel(Object originalModel, Journaler journaler, Snapshotter snapshotter) throws IOException,
			ClassNotFoundException, Exception {
		long lastSequence = snapshotter.findLatestVersion();
		if (lastSequence == -1) {
			this.model = originalModel;
			sequence = 1;
			snapshot();
		} else {
			sequence = lastSequence;
			this.model = snapshotter.read(sequence);
			sequence = sequence + 1;
			long journalVersion = journaler.findInitialJournal(sequence);
			try {
				ObjectInput input = journaler.inputForVersion(journalVersion);
				long recoveredsequence = recoverPendingTransactions(journalVersion, input);
				if (recoveredsequence > sequence)
					sequence = recoveredsequence;
			} catch (FileNotFoundException nfe) {
			}
		}
	}

	public void close() throws IOException {
		journaler.close();
	}

	public Object getProxy() throws IllegalArgumentException {
		ClassLoader classLoader = model.getClass().getClassLoader();
		Class<?>[] proxyInterfaces = model.getClass().getInterfaces();
		Class<?>[] snapshotableInterfaces = { Snapshotable.class };
		Class<?>[] allInterfaces = new Class<?>[proxyInterfaces.length + snapshotableInterfaces.length];
		System.arraycopy(proxyInterfaces, 0, allInterfaces, 0, proxyInterfaces.length);
		System.arraycopy(snapshotableInterfaces, 0, allInterfaces, proxyInterfaces.length,
				snapshotableInterfaces.length);
		return Proxy.newProxyInstance(classLoader, allInterfaces, this);
	}

	// this is the routine that intercepts method calls
	public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
		try {
			if (method.getDeclaringClass() == Snapshotable.class) {
				// snapshot
				writeLock.lock();
				try {
					return method.invoke(this, args);
				} finally {
					writeLock.unlock();
				}
			}
			// if the method has been flagged as transactional, execute it
			// persistently
			if (method.isAnnotationPresent(Transactional.class)) {
				if (atomicity == Atomicity.Strict) {
					trialInvoke(method, args);
				}
				return transactionalInvoke(method, args);
			} else {
				// else execute it directly non transactionally
				return directInvoke(method, args);
			}
		} catch (InvocationTargetException e) {
			throw e.getCause();
		}
	}

	public Object directInvoke(Method method, Object[] args) throws Throwable {
		readLock.lock();
		try {
			return method.invoke(model, args);
		} finally {
			readLock.unlock();
		}
	}

	public Object transactionalInvoke(Method method, Object[] args) throws Exception {
		Transaction tx = new Transaction(method.getName(), (Object[]) DeepCopier.copy(args));
		writeLock.lock();
		try {
			Object result = method.invoke(model, args);
			journaler.journal(tx, sequence);
			++sequence;
			return result;
		} finally {
			writeLock.unlock();
		}
	}

	// needed for client
	public void localInvoke(Method method, Object[] args) throws Exception {
		transactionalInvoke(method, args);
	}

	private void trialInvoke(Method method, Object[] args) throws Exception {
		trialLock.lock();
		try {
			if (trialModel == null)
				trialModel = DeepCopier.copyParallel(model);
			Object[] copyArgs = (Object[]) DeepCopier.copy(args);
			try {
				method.invoke(trialModel, copyArgs);
			} catch (InvocationTargetException t) {
				trialModel = null;
				if (t.getCause() instanceof Exception)
					throw (Exception) t.getCause();
				else
					throw t;
			} catch (Exception e) {
				trialModel = null;
				throw e;
			}
		} finally {
			trialLock.unlock();
		}
	}

	private long recoverPendingTransactions(long initialTransaction, ObjectInput input) throws Exception {
		MethodCache reflector = new MethodCache();
		long recoveringTransaction = initialTransaction;
		while (true) {
			try {
				Transaction tx = (Transaction) input.readObject();
				if (recoveringTransaction >= sequence) {
					String methodName = tx.name;
					Object[] args = tx.args;
					Method method = reflector.getCachedMethod(model.getClass(), methodName, args);
					method.invoke(model, args);
				}
				recoveringTransaction++;
			} catch (InvocationTargetException te) {
				recoveringTransaction++;
				Logger logger = PrevaylerLogger.getLogger(this.getClass().getSimpleName());
				logger.log(Level.WARNING, "tx " + (recoveringTransaction-1) + " " + te.getCause());
			} catch (EOFException eof) {
				input.close();
				try {
					input = journaler.inputForVersion(recoveringTransaction);
				} catch (FileNotFoundException e) {
					break;
				}
			}
		}
		return recoveringTransaction;
	}

	public void snapshot() throws IOException {
		snapshotter.write(model, sequence - 1);
		journaler.compressFrozen();
	}

	@Override
	public Object model() {
		return model;
	}

	public FileInfo[] getFrozenFileNames() {
		List<FileInfo> frozenJournalFiles = journaler.getFrozenFiles();
		List<FileInfo> frozenSnapshotFiles = snapshotter.getFrozenFiles();
		ArrayList<FileInfo> allFiles = new ArrayList<FileInfo>(frozenJournalFiles);
		allFiles.addAll(frozenSnapshotFiles);
		FileInfo[] fileinfos = new FileInfo[allFiles.size()];
		for (int i = 0; i < fileinfos.length; i++) {
			fileinfos[i] = allFiles.get(i);
		}
		return fileinfos;
	}

	public File getFrozenFile(String filename) {
		return new File(journaler.dir, filename);
	}

	@Override
	public File dataDir() {
		return dataDir;
	}

	public long sequence() {
		return sequence;
	}

	public ConfigurationStore configuration() {
		ConfigurationStore cStore = new ConfigurationStore(journaler.durability, isolation, atomicity,
				snapshotter.aliases());
		return cStore;
	}

	public Transaction getWarmTx(long nextSequence) throws AlreadyFrozenException {
		return journaler.getWarmTx(nextSequence);
	}

	// allow attaching a Interpreter (Groovy or Javascript)
	public void setEvaluator(Object evaluator, Method evaluateMethod) {
		this.evaluator = evaluator;
		this.evaluateMethod = evaluateMethod;
	}

	protected Object evaluate(Transaction tx) throws Exception {
		if (evaluateMethod == null) {
			return "Not implemented - evaluate method not available";
		}
		return evaluateMethod.invoke(evaluator, tx);
	};

	public ArrayList<TransactionTuple> getTransactionList() throws IOException, ClassNotFoundException {
		close();
		ArrayList<TransactionTuple> txList = new ArrayList<TransactionTuple>();
		long lastSequence = snapshotter.findLatestVersion();
		if (lastSequence > -1) {
			long sequence = lastSequence + 1;
			long journalVersion = journaler.findInitialJournal(sequence);
			try {
				ObjectInput input = journaler.inputForVersion(journalVersion);
				long recoveringTransaction = sequence;
				while (true) {
					try {
						Transaction tx = (Transaction) input.readObject();
						txList.add(new TransactionTuple(recoveringTransaction, tx));
						recoveringTransaction++;
					} catch (EOFException eof) {
						input.close();
						try {
							input = journaler.inputForVersion(recoveringTransaction);
						} catch (FileNotFoundException e) {
							break;
						}
					}
				}
			} catch (FileNotFoundException nfe) {
			}
		}
		return txList;
	}

	public void rewriteTransactionList(ArrayList<TransactionTuple> txList, long start) throws Exception {
		long sequence = start;
		Class<?>[] argClasses = { File.class, Durability.class, HashMap.class, Architecture.class };
		Object[] args = { journaler.dir, Durability.Loose, journaler.aliases(), journaler.architecture };
		Constructor<Journaler> constructor = (Constructor<Journaler>) journaler.getClass().getConstructor(argClasses);
		Journaler rewriter = constructor.newInstance(args);
		for (int i = 0; i < txList.size(); i++) {
			Transaction tx = txList.get(i).tx;
			rewriter.journal(tx, sequence);
			++sequence;
		}
		rewriter.close();
		close();
	}

	public void archiveJournals(long fromSequence) {
		File[] journals = dataDir.listFiles(journaler.fileFilter);
		File attic = new File(dataDir.getParentFile(), "ATTIC");
		SimpleDateFormat df = new SimpleDateFormat("yyyyMMMddHHmmss");
		String folderName = df.format(new Date());
		File archiveFolder = new File(attic, folderName);
		archiveFolder.mkdirs();
		Arrays.sort(journals, new Comparator<File>() {
			public int compare(File f1, File f2) {
				return Long.compare(journaler.sequence(f1.getName()),journaler.sequence(f2.getName()));
			}
		});
		// put list of journals that can be zipped after startup here
		for (int i = journals.length - 1; i >= 0; i--) {
			File journal = journals[i];
			long version = journaler.sequence(journal.getName());
			if (version >= fromSequence) {
				journal.renameTo(new File(archiveFolder, journal.getName()));
			}
		}

	}

}