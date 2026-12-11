package com.gmail.macgibbon.david.prevayler;

import java.io.Serializable;

public class Configuration implements Serializable {

	/**
     * 
     */
    private static final long serialVersionUID = 1L;

    public enum Atomicity {
		Strict, Loose
		// foodtaster or not
	}
	
	public enum Durability {
		Strict, Loose
		// synched writes
	}
	
	public enum Isolation {
		Strict, Loose
		// synchronized read
	}
	
	public enum Architecture {
		Server, Replica, Standalone, Client
	}

	public enum Persistance {
		XStream, JavaSerialization
	}
	

	
}
