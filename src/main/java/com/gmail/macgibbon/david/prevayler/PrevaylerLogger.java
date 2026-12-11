package com.gmail.macgibbon.david.prevayler;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.MessageFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.logging.ConsoleHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * See this doc on using java.util.Logging
 * http://www.javapractices.com/topic/TopicAction.do?Id=143
 * 
 * @author James Moger
 * 
 */
public class PrevaylerLogger {

	private static HashMap<String, Logger> loggerMap = new HashMap<String, Logger>();

	public static void main(String[] args) {

		try {
			Logger logger = getLogger("MyLogger", Level.ALL);
			logger.config("This is my config");
			logger.info("This is my info");
			logger.warning("This is my warning");
			logger.severe("This is my severe");
		} catch (SecurityException e) {
			e.printStackTrace();
		}
	}

	public static synchronized Logger getLogger(String name) {
		if (loggerMap.containsKey(name))
			return loggerMap.get(name);
		else {
			Logger newLogger = getLogger(name, null);
			loggerMap.put(name, newLogger);
			return newLogger;
		}		
	}

	public static Logger getLogger(String name, Level minLevel) {
		Logger logger = Logger.getLogger(name);
		logger.setUseParentHandlers(false);
		ConsoleHandler ch = new ConsoleHandler();
		ch.setFormatter(new Logformat());
		logger.addHandler(ch);
		if (minLevel != null)
			logger.setLevel(minLevel);
		return logger;
	}
}

class Logformat extends Formatter {

	Date dat = new Date();
	private final static String format = "{0,date,short} {0,time,short}";
	private MessageFormat formatter;

	private Object args[] = new Object[3];

	private String lineSeparator = System.lineSeparator();

	public synchronized String format(LogRecord record) {
		// Minimize memory allocations here.
		dat.setTime(record.getMillis());
		args[0] = dat;

		StringBuffer datetext = new StringBuffer();
		if (formatter == null)
			formatter = new MessageFormat(format);
		formatter.format(args, datetext, null);

		StringBuilder sb = new StringBuilder();
		sb.append(rightPad(record.getLevel().getLocalizedName(), 10, ' '));
		sb.append(datetext);
		sb.append("   ");
		sb.append(rightPad(record.getLoggerName(), 17, ' '));		
		sb.append(formatMessage(record));
		sb.append(lineSeparator);

		// If we have a throwable
		if (record.getThrown() != null) {
			try {
				appendThrowable(record.getThrown(), sb);
			} catch (Exception ex) {
			}
		}
		return sb.toString();
	}

	protected void appendThrowable(Throwable throwable, StringBuilder sb) {
		StringWriter sw = new StringWriter();
		PrintWriter pw = new PrintWriter(sw);
		throwable.printStackTrace(pw);
		pw.close();
		sb.append(sw.toString());
	}

	private static final int PAD_LIMIT = 8192;

	public boolean isEmpty(String str) {
		return str == null || str.length() == 0;
	}

	public String rightPad(String str, int size, char padChar) {
		if (str == null) {
			return null;
		}
		int pads = size - str.length();
		if (pads <= 0) {
			return str; // returns original String when possible
		}
		if (pads > PAD_LIMIT) {
			return rightPad(str, size, String.valueOf(padChar));
		}
		return str.concat(padding(pads, padChar));
	}

	public String rightPad(String str, int size, String padStr) {
		if (str == null) {
			return null;
		}
		if (isEmpty(padStr)) {
			padStr = " ";
		}
		int padLen = padStr.length();
		int strLen = str.length();
		int pads = size - strLen;
		if (pads <= 0) {
			return str; // returns original String when possible
		}
		if (padLen == 1 && pads <= PAD_LIMIT) {
			return rightPad(str, size, padStr.charAt(0));
		}

		if (pads == padLen) {
			return str.concat(padStr);
		} else if (pads < padLen) {
			return str.concat(padStr.substring(0, pads));
		} else {
			char[] padding = new char[pads];
			char[] padChars = padStr.toCharArray();
			for (int i = 0; i < pads; i++) {
				padding[i] = padChars[i % padLen];
			}
			return str.concat(new String(padding));
		}
	}
	
	 private String padding(int repeat, char padChar) throws IndexOutOfBoundsException {
	        if (repeat < 0) {
	            throw new IndexOutOfBoundsException("Cannot pad a negative amount: " + repeat);
	        }
	        final char[] buf = new char[repeat];
	        for (int i = 0; i < buf.length; i++) {
	            buf[i] = padChar;
	        }
	        return new String(buf);
	    }
}