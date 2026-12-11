package com.gmail.macgibbon.david.prevayler;

import java.io.File;
import java.io.Serializable;

public class FileInfo implements Serializable {
	
	private static final long serialVersionUID = 1L;
	
	public String name;
	public long timestamp;
	public long size;
	
	public FileInfo(File dir, String name) {
		this(new File(dir,name));
	}
	
	public FileInfo(File file) {
		this.name = file.getName();
		this.timestamp = file.lastModified();
		this.size = file.length();
	}

	@Override
	public boolean equals(Object obj) {
		if ((obj != null) && (obj instanceof FileInfo)) {
		    return (this.size == ((FileInfo) obj).size) && 
		    (this.timestamp == ((FileInfo) obj).timestamp) && 
		    (this.name.equals(((FileInfo) obj).name)) ;
		}
		return false;
	}	
	
}
