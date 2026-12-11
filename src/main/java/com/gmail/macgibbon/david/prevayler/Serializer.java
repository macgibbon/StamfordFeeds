package com.gmail.macgibbon.david.prevayler;
import java.io.File;
import java.io.FileFilter;

public abstract class Serializer {
	protected static final String format = "0000000000000000000";
	private final int DIGITS_IN_FILENAME = format.length();	
	protected static final int BUFFSIZE = 1024 * 16;
	protected final String ZIP_EXTENSION = ".gz";
	
	
	protected String name(long sequence) {
		String fileName = "0000000000000000000" + sequence;
		return fileName.substring(fileName.length() - DIGITS_IN_FILENAME) + "." + suffix();
	}

	protected abstract String suffix();

	protected long sequence(String name) {
		return Long.parseLong(name.substring(0, name.indexOf(".")));
	}
	
	protected FileFilter fileFilter = new FileFilter() {
		String FILENAME_PATTERN = "\\d{" + DIGITS_IN_FILENAME + "}\\." + suffix()+ "[\\" + ZIP_EXTENSION + "]*";
		@Override
		public boolean accept(File file) {
			return file.getName().matches(FILENAME_PATTERN) && (file.length() > 0);
		}
	};
	
}
