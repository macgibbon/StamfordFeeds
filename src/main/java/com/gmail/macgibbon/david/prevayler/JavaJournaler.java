package com.gmail.macgibbon.david.prevayler;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectInputStream;
import java.io.ObjectOutput;
import java.io.ObjectOutputStream;
import java.util.HashMap;
import java.util.zip.GZIPInputStream;

import com.gmail.macgibbon.david.prevayler.Configuration.*;

// Journaler using plain java serialization
public class JavaJournaler extends Journaler {	
	
	public JavaJournaler(File dir, Durability durability, Architecture architecture) {
		super(dir, durability, architecture);
	}

	@Override
	public synchronized void createOutputJournal(long sequence) throws IOException {
		ObjectOutput outputJournalToClose = oos;
		journalFile = new File(dir, name(sequence));
		journalStartSequence.set(sequence);
		fos = new FileOutputStream(journalFile);
		if (durability == Durability.Strict)
			oos = new ObjectOutputStream(fos);
		else
			oos = new ObjectOutputStream(new BufferedOutputStream(fos,BUFFSIZE));		
		try {
			if (outputJournalToClose != null)
				outputJournalToClose.close();
		} catch (IOException iox) {
		}
		resetWarmList();
	}

	@Override
	public synchronized ObjectInput inputForVersion(long version) throws IOException {
		String filename = name(version);
		File file = new File(dir, filename + ZIP_EXTENSION);
		if (file.exists())
			return new ObjectInputStream(new GZIPInputStream(new BufferedInputStream(new FileInputStream(file), BUFFSIZE)));
		file = new File(dir, filename);
		if (file.exists())
			return new ObjectInputStream(new BufferedInputStream(new FileInputStream(file), BUFFSIZE));
		else
			throw new FileNotFoundException(filename);
	}

	@Override
	protected String suffix() {
		return "journal";
	}

	@Override
	public synchronized HashMap<String, Class<?>> aliases() {
		return new HashMap<String, Class<?>>();
	}
	
}
