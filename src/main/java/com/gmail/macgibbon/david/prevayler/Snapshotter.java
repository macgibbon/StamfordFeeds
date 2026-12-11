package com.gmail.macgibbon.david.prevayler;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public abstract class Snapshotter extends Serializer {
	
	protected File dir;
	protected HashMap<String, Class<?>> aliases = new HashMap<String, Class<?>>();

	public Snapshotter(File dir) {
		super();
		this.dir = dir;
	}

	public synchronized long findLatestVersion() throws IOException {
		File[] files = dir.listFiles(fileFilter);
		if (files == null)
			throw new IOException("Error reading file list from directory " + dir);
		long latestVersion = -1;
		for (int i = 0; i < files.length; i++) {
			File candidateSnapshot = files[i];
			long candidateVersion = sequence(candidateSnapshot.getName());
			if (candidateVersion > latestVersion) {
				latestVersion = candidateVersion;
			}
		}
		return latestVersion;
	}	
	
	public synchronized List<FileInfo> getFrozenFiles() {
		File[] dirFiles = dir.listFiles(fileFilter);
		ArrayList<FileInfo> frozenList = new ArrayList<FileInfo>();		
		for (File file : dirFiles) {
			frozenList.add(new FileInfo(file));
		}
		return frozenList;
	}
	
	public abstract Object read(long sequence) throws IOException, ClassNotFoundException;
	public abstract void write(Object o, long sequence) throws IOException;

	public HashMap<String, Class<?>> aliases() {
		return aliases ;
	}
}
