package com.gmail.macgibbon.david.prevayler;

import java.io.Serializable;
import java.util.HashMap;

import com.gmail.macgibbon.david.prevayler.Configuration.Architecture;
import com.gmail.macgibbon.david.prevayler.Configuration.Atomicity;
import com.gmail.macgibbon.david.prevayler.Configuration.Durability;
import com.gmail.macgibbon.david.prevayler.Configuration.Isolation;
import com.gmail.macgibbon.david.prevayler.Configuration.Persistance;

public class ConfigurationStore implements Serializable {
	
	/**
     * 
     */
    private static final long serialVersionUID = 1L;
    @SuppressWarnings("unchecked")
	public ConfigurationStore(Object... args) {
		super();
		for (Object object : args) {
			// Strict Atomicity uses trial invoke on trial model to ensure
			// transaction will complete fully, doubles memory requirement
			if (object instanceof Atomicity)
				atomicity = (Atomicity) object;
			// Strict Isolation synchronizes reads, for example if reads use a
			// global non thread safe variable like a DateFormat
			if (object instanceof Isolation)
				isolation = (Isolation) object;
			// Strict Durability forces blocking file flush, restricts tx rate
			// to less than (1000/ seek time in ms) about 80 per second
			if (object instanceof Durability)
				durability = (Durability) object;
			if (object instanceof Persistance)
				persistance = (Persistance) object;
			if (object instanceof Architecture)
				architecture = (Architecture) object;
			if (object instanceof HashMap)
				aliases = (HashMap<String, Class<?>>) object;
		}
	}
	public ConfigurationStore(Atomicity atomicity, Durability durability, Isolation isolation,
			Architecture architecture, Persistance persistance, HashMap<String, Class<?>> aliases) {
		super();
		this.atomicity = atomicity;
		this.durability = durability;
		this.isolation = isolation;
		this.architecture = architecture;
		this.persistance = persistance;
		this.aliases = aliases;
	}
	
	public Atomicity atomicity;
	public Durability durability;
	public Isolation isolation;
	public Architecture architecture;
	public Persistance persistance;
	public HashMap<String, Class<?>> aliases;
}
