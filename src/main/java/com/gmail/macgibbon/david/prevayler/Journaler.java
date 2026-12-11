package com.gmail.macgibbon.david.prevayler;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.GZIPOutputStream;

import com.gmail.macgibbon.david.prevayler.Configuration.Architecture;
import com.gmail.macgibbon.david.prevayler.Configuration.Durability;

public abstract class Journaler extends Serializer implements Runnable {

	protected static final int DEFAULT_SIZE_THRESHOLD = 20 * 1024 * 1024;
	protected File dir;
	protected final Durability durability;
	protected FileOutputStream fos;
	protected File journalFile;
	protected AtomicLong journalStartSequence;
	protected ObjectOutput oos;
	protected int sizeThreshold;
	protected ConcurrentSkipListMap<Long, Transaction> warmMap;
	protected ConcurrentLinkedQueue<Transaction> pendingWrites;
	protected ExecutorService writeExecutor;
	protected Architecture architecture;

	static private ThreadFactory journalerFactory = new ThreadFactory() {

		@Override
		public Thread newThread(Runnable r) {
			Thread t = new Thread(r);
			t.setName("Journaler");
			return t;
		}
	};

	public Journaler(File dir, Durability durability, Architecture architecture) {
		this.architecture = architecture;
		this.dir = dir;
		this.sizeThreshold = DEFAULT_SIZE_THRESHOLD;
		this.durability = durability;
		if (architecture == Architecture.Server)
			warmMap = new ConcurrentSkipListMap<Long, Transaction>();
		journalStartSequence = new AtomicLong(-1L);
		resetWarmList();
		if (durability == Durability.Loose) {
			pendingWrites = new ConcurrentLinkedQueue<Transaction>();
			writeExecutor = Executors.newSingleThreadExecutor(journalerFactory);
			writeExecutor.execute(this);
		}
	}

	public abstract HashMap<String, Class<?>> aliases();

	public synchronized void close() {
		if (writeExecutor != null) {
			try {
				waitForPendingWrites();
			} catch (InterruptedException e) {
				// preserve existing swallow behavior while exposing branch for tests
			}
			writeExecutor.shutdownNow();
		}
		if (oos != null) {
			try {
				oos.close();
			} catch (IOException e) {
			}
		}
		if (fos != null) {
			try {
				fos.close();
			} catch (IOException e) {
			}
		}
	}

	protected void waitForPendingWrites() throws InterruptedException {
		while ((pendingWrites != null) && (!pendingWrites.isEmpty())) {
			Thread.sleep(500);
		}
	}

	public synchronized void compressFrozen() {
		File[] journals = dir.listFiles(fileFilter);
		for (File file : journals) {
			boolean isNotCompressed = !file.getName().endsWith(ZIP_EXTENSION);
			boolean isNotCurrent = !file.equals(journalFile);
			if (isNotCompressed && isNotCurrent) {
				try {
					compressFile(file);
				} catch (IOException e) {
					onCompressFileError(file, e);
				}
			}
		}
	}

	protected void onCompressFileError(File file, IOException error) {
		// intentionally swallowed to keep background maintenance non-fatal
	}

	public synchronized long findInitialJournal(long initialTransactionWanted) {
		File[] journals = dir.listFiles(fileFilter);
		Arrays.sort(journals, new Comparator<File>() {
			public int compare(File f1, File f2) {
				return Long.compare(sequence(f1.getName()),(sequence(f2.getName())));
			}
		});
		// put list of journals that can be zipped after startup here
		for (int i = journals.length - 1; i >= 0; i--) {
			File journal = journals[i];
			long version = sequence(journal.getName());
			if (version <= initialTransactionWanted) {
				return version;
			}
		}
		return -1;
	}

	public synchronized List<FileInfo> getFrozenFiles() {
		compressFrozen();
		File[] dirFiles = dir.listFiles(fileFilter);
		ArrayList<FileInfo> frozenList = new ArrayList<FileInfo>();
		for (File file : dirFiles) {
			if (!file.equals(journalFile)) {
				frozenList.add(new FileInfo(file));
			}
		}
		return frozenList;
	}

	public synchronized Transaction getWarmTx(long nextSequence) throws AlreadyFrozenException {
		if (architecture != Architecture.Server)
			throw new RuntimeException("getWarmTx call on non Server architecture");
		if (nextSequence < journalStartSequence.longValue())
			throw new AlreadyFrozenException();
		return warmMap.get(nextSequence);
	}

	// implemented by sub class
	public abstract ObjectInput inputForVersion(long version) throws IOException;

	// normally protected by locks in calling function
	public synchronized void journal(Transaction tx, long sequence) throws IOException {
		if (!isOutputJournalStillValid()) {
			createOutputJournal(sequence);
		}
		if (durability == Durability.Strict) {
			oos.writeObject(tx);
			oos.flush();
			fos.getFD().sync();
		} else {
			pendingWrites.add(tx);
		}
		if (architecture == Architecture.Server)
			warmMap.put(sequence, tx);
	}

	protected void compressFile(File fileToCompress) throws IOException {
		String outFilename = fileToCompress.getName() + ZIP_EXTENSION;
		File dir = fileToCompress.getParentFile();
		GZIPOutputStream gzout = null;
		FileInputStream fis = null;
		boolean okToDelete = false;
		try {
			fis = new FileInputStream(fileToCompress);
			File newFile = new File(dir, outFilename);
			File tempFile = File.createTempFile("temp", "compressed", dir);
			try {
				gzout = new GZIPOutputStream(new FileOutputStream(tempFile), BUFFSIZE);
				byte[] buf = new byte[BUFFSIZE]; // size can be
				int len;
				while ((len = fis.read(buf)) > 0) {
					gzout.write(buf, 0, len);
				}
			} finally {
				gzout.close();
				tempFile.renameTo(newFile);
				okToDelete = true;
			}
		} finally {
			fis.close();
			if (okToDelete)
				fileToCompress.delete();
		}
	}

	private boolean isOutputJournalStillValid() {
		return oos != null && !isOutputJournalTooBig();
	}

	private boolean isOutputJournalTooBig() {
		try {
			return sizeThreshold != 0 && outputJournalPosition() >= sizeThreshold;
		} catch (IOException e) {
			return true;
		}
	}

	protected long outputJournalPosition() throws IOException {
		return fos.getChannel().position();
	}

	protected abstract void createOutputJournal(long sequence) throws IOException;

	protected void resetWarmList() {
		if (architecture == Architecture.Server) {
			Map<Long, Transaction> newlyColdMap = warmMap.headMap(journalStartSequence.get());
			for (Long txSequence : newlyColdMap.keySet()) {
				warmMap.remove(txSequence);
			}
		}
	}

	@Override
	public void run() {
		boolean dirty = false;
		boolean done = false;
		while (true) {
			Transaction tx;
			try {
				tx = pendingWrites.poll();
				if (tx != null) {
					oos.writeObject(tx);
					dirty = true;
				} else {
					if (dirty) {
						oos.flush();
						fos.getFD().sync();
						dirty = false;
						// System.out.println("synced");
					} else {
						if (done)
							break;
						Thread.sleep(100);
					}
				}
			} catch (InterruptedException ie) {
				done = true;		
			} catch (Exception e) {
				System.out.println(e);
			}

		}

	}
}