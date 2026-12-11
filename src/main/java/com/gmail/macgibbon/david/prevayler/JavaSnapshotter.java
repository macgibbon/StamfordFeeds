package com.gmail.macgibbon.david.prevayler;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class JavaSnapshotter extends Snapshotter {

	public JavaSnapshotter(File dir) {
		super(dir);
	}

	@Override
	public synchronized Object read(long sequence) throws IOException, ClassNotFoundException {
		String fileName = name(sequence) + ZIP_EXTENSION;
		File file = new File(dir, fileName);
		ObjectInputStream ois = new ObjectInputStream(new GZIPInputStream(new FileInputStream(file), BUFFSIZE));
		try {
			return  ois.readObject();
		} finally {
			ois.close();
		}
	}

	@Override
	public synchronized void write(Object o, long sequence) throws IOException {
		String fileName = name(sequence) + ZIP_EXTENSION;
		File tempFile = File.createTempFile("snapshot" + sequence + "temp", "generatingSnapshot", dir);
		ObjectOutputStream oos = new ObjectOutputStream(new GZIPOutputStream(new FileOutputStream(tempFile), BUFFSIZE));
		try {
			oos.writeObject(o);
		} finally {
			oos.close();
		}
		File permanent = new File(dir, fileName);
		permanent.delete();
		if (!tempFile.renameTo(permanent))
			throw new IOException("Temporary snapshot file generated: " + tempFile
					+ "\nUnable to rename it permanently to: " + permanent);

	}

	@Override
	protected String suffix() {
		return "snapshot";
	}


}
