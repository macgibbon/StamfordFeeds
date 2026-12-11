package com.gmail.macgibbon.david.prevayler;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectInputStream;
import java.io.ObjectOutput;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CoreLibraryTest {

    @TempDir
    File tempDir;

    private static class DummySerializer extends Serializer {
        @Override
        protected String suffix() {
            return "dummy";
        }

        String exposeName(long sequence) {
            return name(sequence);
        }

        long exposeSequence(String fileName) {
            return sequence(fileName);
        }

        boolean accept(File f) {
            return fileFilter.accept(f);
        }
    }

    private static class Overloads {
        public String hello(Integer v) { return "integer"; }
        public String hello(Object v) { return "object"; }
    }

    private static class NullOverloads {
        public String pick(String s) { return "str"; }
        public String pick(int i) { return "int"; }
    }

    @Test
    void serializerNameSequenceAndFilterWork() throws Exception {
        DummySerializer serializer = new DummySerializer();
        String generated = serializer.exposeName(42L);
        assertTrue(generated.endsWith(".dummy"));
        assertEquals(42L, serializer.exposeSequence(generated));

        File ok = new File(tempDir, generated);
        try (FileOutputStream fos = new FileOutputStream(ok)) {
            fos.write(1);
        }

        File wrong = new File(tempDir, "wrong-name.dummy");
        Files.write(wrong.toPath(), "x".getBytes(StandardCharsets.UTF_8));

        File empty = new File(tempDir, serializer.exposeName(43L));
        assertTrue(empty.createNewFile());

        assertTrue(serializer.accept(ok));
        assertFalse(serializer.accept(wrong));
        assertFalse(serializer.accept(empty));
    }

    @Test
    void deepCopierCopiesAndFailsForNonSerializable() {
        ArrayList<String> source = new ArrayList<String>();
        source.add("a");
        source.add("b");

        ArrayList<String> copy = DeepCopier.copy(source);
        assertEquals(source, copy);
        assertNotSame(source, copy);

        ArrayList<String> parallelCopy = DeepCopier.copyParallel(source);
        assertEquals(source, parallelCopy);
        assertNotSame(source, parallelCopy);

        assertThrows(RuntimeException.class, () -> DeepCopier.copy(new Object()));
        assertThrows(RuntimeException.class, () -> DeepCopier.copyParallel(new Object()));
    }

    @Test
    void deepCopierInterruptedCallerPathThrowsRuntimeException() {
        ArrayList<String> source = new ArrayList<String>();
        source.add("x");

        Thread.currentThread().interrupt();
        try {
            assertThrows(RuntimeException.class, () -> DeepCopier.copyParallel(source));
        } finally {
            // Clear interrupt status so it does not leak to other tests.
            Thread.interrupted();
        }
    }

    @Test
    void methodCacheResolvesAndCaches() throws Exception {
        MethodCache cache = new MethodCache();

        Method m1 = cache.getCachedMethod(Overloads.class, "hello", new Object[] { Integer.valueOf(1) });
        Method m2 = cache.getCachedMethod(Overloads.class, "hello", new Object[] { Integer.valueOf(1) });
        assertSame(m1, m2);
        assertEquals(Integer.class, m1.getParameterTypes()[0]);

        Method nullMethod = cache.getCachedMethod(NullOverloads.class, "pick", new Object[] { null });
        assertEquals(String.class, nullMethod.getParameterTypes()[0]);

        assertThrows(NoSuchMethodException.class, () ->
                cache.getCachedMethod(Overloads.class, "missing", new Object[] { "x" }));
    }

    @Test
    void configurationStoreConstructorsAssignValues() {
        HashMap<String, Class<?>> aliases = new HashMap<String, Class<?>>();
        aliases.put("tx", Transaction.class);

        ConfigurationStore fromVarArgs = new ConfigurationStore(
                Configuration.Atomicity.Strict,
                Configuration.Durability.Loose,
                Configuration.Isolation.Strict,
                Configuration.Architecture.Server,
                Configuration.Persistance.JavaSerialization,
                aliases);

        assertEquals(Configuration.Atomicity.Strict, fromVarArgs.atomicity);
        assertEquals(Configuration.Durability.Loose, fromVarArgs.durability);
        assertEquals(Configuration.Isolation.Strict, fromVarArgs.isolation);
        assertEquals(Configuration.Architecture.Server, fromVarArgs.architecture);
        assertEquals(Configuration.Persistance.JavaSerialization, fromVarArgs.persistance);
        assertEquals(aliases, fromVarArgs.aliases);

        ConfigurationStore typed = new ConfigurationStore(
                Configuration.Atomicity.Loose,
                Configuration.Durability.Strict,
                Configuration.Isolation.Loose,
                Configuration.Architecture.Client,
                Configuration.Persistance.XStream,
                aliases);

        assertEquals(Configuration.Atomicity.Loose, typed.atomicity);
        assertEquals(Configuration.Durability.Strict, typed.durability);
        assertEquals(Configuration.Isolation.Loose, typed.isolation);
        assertEquals(Configuration.Architecture.Client, typed.architecture);
        assertEquals(Configuration.Persistance.XStream, typed.persistance);
    }

    @Test
    void transactionProtectedCtorAndSerializationPathWork() throws Exception {
        Transaction tx = new Transaction();
        tx.name = "ctor";
        tx.args = new Object[] { 1, "v" };

        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bout);
        oos.writeObject(tx);
        oos.close();

        ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bout.toByteArray()));
        Transaction roundTrip = (Transaction) ois.readObject();
        ois.close();

        assertEquals(tx, roundTrip);
    }

    @Test
    void methodKeyToStringPathIsCovered() throws Exception {
        MethodCache cache = new MethodCache();
        Class<?> keyClass = Class.forName("com.gmail.macgibbon.david.prevayler.MethodCache$MethodKey");
        Constructor<?> ctor = keyClass.getDeclaredConstructor(MethodCache.class, String.class, Class[].class);
        ctor.setAccessible(true);
        Object key = ctor.newInstance(cache, "f", new Class<?>[] { String.class, Integer.class });
        String text = key.toString();
        assertTrue(text.contains("f"));
        assertTrue(text.contains("String"));
        assertTrue(text.contains("Integer"));
    }

    private static class ThrowOnCloseOutput implements ObjectOutput {
        @Override public void writeObject(Object obj) throws IOException { }
        @Override public void write(int b) throws IOException { }
        @Override public void write(byte[] b) throws IOException { }
        @Override public void write(byte[] b, int off, int len) throws IOException { }
        @Override public void flush() throws IOException { }
        @Override public void close() throws IOException { throw new IOException("close failed"); }
        @Override public void writeBoolean(boolean v) throws IOException { }
        @Override public void writeByte(int v) throws IOException { }
        @Override public void writeShort(int v) throws IOException { }
        @Override public void writeChar(int v) throws IOException { }
        @Override public void writeInt(int v) throws IOException { }
        @Override public void writeLong(long v) throws IOException { }
        @Override public void writeFloat(float v) throws IOException { }
        @Override public void writeDouble(double v) throws IOException { }
        @Override public void writeBytes(String s) throws IOException { }
        @Override public void writeChars(String s) throws IOException { }
        @Override public void writeUTF(String s) throws IOException { }
    }

    private static class BareJournaler extends Journaler {
        BareJournaler(File dir) {
            super(dir, Configuration.Durability.Strict, Configuration.Architecture.Standalone);
        }

        @Override
        public HashMap<String, Class<?>> aliases() {
            return new HashMap<String, Class<?>>();
        }

        @Override
        public ObjectInput inputForVersion(long version) throws IOException {
            throw new IOException("not used");
        }

        @Override
        protected void createOutputJournal(long sequence) throws IOException {
            // not used in this test helper
        }

        @Override
        protected String suffix() {
            return "journal";
        }
    }

    private static class HookJournaler extends Journaler {
        boolean compressErrorCalled;
        boolean createOutputCalled;
        boolean throwOnWait;
        boolean throwOnPosition;
		boolean throwOnCompress;

        HookJournaler(File dir, Configuration.Durability durability) {
            super(dir, durability, Configuration.Architecture.Standalone);
        }

        @Override
        public HashMap<String, Class<?>> aliases() {
            return new HashMap<String, Class<?>>();
        }

        @Override
        public ObjectInput inputForVersion(long version) throws IOException {
            throw new IOException("not used");
        }

        @Override
        protected void createOutputJournal(long sequence) throws IOException {
            createOutputCalled = true;
        }

        @Override
        protected String suffix() {
            return "journal";
        }

        @Override
        protected void waitForPendingWrites() throws InterruptedException {
            if (throwOnWait)
                throw new InterruptedException("simulated");
            super.waitForPendingWrites();
        }

        @Override
        protected void onCompressFileError(File file, IOException error) {
            compressErrorCalled = true;
        }

        @Override
        protected long outputJournalPosition() throws IOException {
            if (throwOnPosition)
                throw new IOException("simulated");
            return 0;
        }

		@Override
		protected void compressFile(File fileToCompress) throws IOException {
			if (throwOnCompress)
				throw new IOException("simulated");
			super.compressFile(fileToCompress);
		}
    }

    private static class BrokenLogformat extends Logformat {
        @Override
        protected void appendThrowable(Throwable throwable, StringBuilder sb) {
            throw new RuntimeException("simulated");
        }
    }

    @Test
    void valueObjectsAndLoggerFormattingWork() {
        Transaction tx1 = new Transaction("m", new Object[] { 1, "x" });
        Transaction tx2 = new Transaction("m", new Object[] { 1, "x" });
        Transaction tx3 = new Transaction("n", new Object[] { 1, "x" });
        assertEquals(tx1, tx2);
        assertEquals(tx1.hashCode(), tx2.hashCode());
        assertNotEquals(tx1, tx3);
        assertNotEquals(tx1, "not-a-transaction");

        FileInfo info1 = new FileInfo(tempDir, "f1.txt");
        FileInfo info2 = new FileInfo(new File(tempDir, "f1.txt"));
        assertEquals(info1, info2);
        assertNotEquals(info1, null);

        TransactionTuple tuple = new TransactionTuple(10L, tx1);
        assertTrue(tuple.toString().contains("10"));
        assertTrue(tuple.toString().contains("m"));

        Logger logger1 = PrevaylerLogger.getLogger("test-logger");
        Logger logger2 = PrevaylerLogger.getLogger("test-logger");
        assertSame(logger1, logger2);

        Logger logger3 = PrevaylerLogger.getLogger("test-logger-level", Level.WARNING);
        assertEquals(Level.WARNING, logger3.getLevel());

        Logformat fmt = new Logformat();
        assertNull(fmt.rightPad(null, 3, ' '));
        assertNull(fmt.rightPad(null, 3, "x"));
        assertEquals("abc", fmt.rightPad("abc", 2, ' '));
        assertEquals("ab  ", fmt.rightPad("ab", 4, ' '));
        assertEquals("abxy", fmt.rightPad("ab", 4, "xy"));
        assertEquals("abxy", fmt.rightPad("ab", 4, "xyz"));
        assertEquals("abx", fmt.rightPad("ab", 3, "xyz"));
        assertEquals("abxyxy", fmt.rightPad("ab", 6, "xy"));
        assertEquals("ab  ", fmt.rightPad("ab", 4, ""));
        assertEquals("axx", fmt.rightPad("a", 3, "x"));
        assertEquals("abc", fmt.rightPad("abc", 3, "xyz"));
        assertThrows(IndexOutOfBoundsException.class, () -> {
            Method m = Logformat.class.getDeclaredMethod("padding", int.class, char.class);
            m.setAccessible(true);
            try {
                m.invoke(fmt, -1, 'z');
            } catch (java.lang.reflect.InvocationTargetException e) {
                throw (RuntimeException) e.getCause();
            }
        });

        String hugeChar = fmt.rightPad("a", 9002, 'z');
        assertEquals(9002, hugeChar.length());
         String huge = fmt.rightPad("a", 9002, "xy");
         assertEquals(9002, huge.length());

        LogRecord rec = new LogRecord(Level.SEVERE, "boom");
        rec.setLoggerName("lg");
        rec.setThrown(new IllegalStateException("bad"));
        String rendered = fmt.format(rec);
        assertTrue(rendered.contains("boom"));
        assertTrue(rendered.contains("IllegalStateException"));

        BrokenLogformat brokenFmt = new BrokenLogformat();
        String renderedBroken = brokenFmt.format(rec);
        assertTrue(renderedBroken.contains("boom"));

         new PrevaylerLogger();
         PrevaylerLogger.main(new String[] {});
    }

    @Test
    void snapshotterAndJournalerPathsWork() throws Exception {
        JavaSnapshotter snapshotter = new JavaSnapshotter(tempDir);
        assertEquals(-1L, snapshotter.findLatestVersion());

        HashMap<String, Integer> model = new HashMap<String, Integer>();
        model.put("a", 1);
        snapshotter.write(model, 5L);
        assertEquals(5L, snapshotter.findLatestVersion());
        Object readBack = snapshotter.read(5L);
        assertEquals(model, readBack);

        List<FileInfo> frozenSnapshots = snapshotter.getFrozenFiles();
        assertFalse(frozenSnapshots.isEmpty());

        File notDirectory = new File(tempDir, "not-a-dir");
        Files.write(notDirectory.toPath(), "x".getBytes(StandardCharsets.UTF_8));
        JavaSnapshotter broken = new JavaSnapshotter(notDirectory);
        assertThrows(IOException.class, broken::findLatestVersion);

        String blockingName = String.format("%019d.snapshot.gz", 6L);
        File blockingDir = new File(tempDir, blockingName);
        assertTrue(blockingDir.mkdirs());
        Files.write(new File(blockingDir, "child").toPath(), "x".getBytes(StandardCharsets.UTF_8));
        assertThrows(IOException.class, () -> snapshotter.write(model, 6L));

        JavaJournaler strict = new JavaJournaler(tempDir, Configuration.Durability.Strict, Configuration.Architecture.Server);
        Transaction tx = new Transaction("op", new Object[] { 1 });
        strict.journal(tx, 7L);
        assertEquals(tx, strict.getWarmTx(7L));
        assertThrows(AlreadyFrozenException.class, () -> strict.getWarmTx(-2L));

        // Force rotation so there is an old journal to compress.
        strict.sizeThreshold = 1;
        strict.journal(new Transaction("op2", new Object[] { 2 }), 8L);
        strict.compressFrozen();

        long initial = strict.findInitialJournal(8L);
        assertTrue(initial >= -1L);

        List<FileInfo> frozenJournals = strict.getFrozenFiles();
        assertNotNull(frozenJournals);

        ObjectInput in = strict.inputForVersion(7L);
        Transaction readTx = (Transaction) in.readObject();
        in.close();
        assertEquals("op", readTx.name);
        assertThrows(FileNotFoundException.class, () -> strict.inputForVersion(999999L));

        JavaJournaler nonServer = new JavaJournaler(tempDir, Configuration.Durability.Strict, Configuration.Architecture.Client);
        assertThrows(RuntimeException.class, () -> nonServer.getWarmTx(1L));

        JavaJournaler loose = new JavaJournaler(tempDir, Configuration.Durability.Loose, Configuration.Architecture.Standalone);
        loose.journal(new Transaction("async", new Object[] {}), 100L);
        loose.close();

        File emptyJournalDir = new File(tempDir, "empty-journal-dir");
        assertTrue(emptyJournalDir.mkdirs());
        JavaJournaler emptyJournaler = new JavaJournaler(emptyJournalDir, Configuration.Durability.Strict,
                Configuration.Architecture.Standalone);
        assertEquals(-1L, emptyJournaler.findInitialJournal(1L));
        emptyJournaler.close();

        BareJournaler bare = new BareJournaler(tempDir);
        bare.oos = new ThrowOnCloseOutput();
        bare.close();

        HookJournaler hookLoose = new HookJournaler(tempDir, Configuration.Durability.Loose);
        hookLoose.throwOnWait = true;
        hookLoose.close();

        String journalName = String.format("%019d.journal", 12L);
        File journalFile = new File(tempDir, journalName);
        Files.write(journalFile.toPath(), "x".getBytes(StandardCharsets.UTF_8));
        HookJournaler hookStrict = new HookJournaler(tempDir, Configuration.Durability.Strict);
        hookStrict.throwOnCompress = true;
        hookStrict.compressFrozen();
        assertTrue(hookStrict.compressErrorCalled);
        hookStrict.close();

        HookJournaler hookPosition = new HookJournaler(tempDir, Configuration.Durability.Loose);
        hookPosition.oos = new ThrowOnCloseOutput();
        hookPosition.fos = new FileOutputStream(new File(tempDir, "hookPosition.tmp"));
        hookPosition.throwOnPosition = true;
        hookPosition.journal(new Transaction("p", new Object[] {}), 50L);
        assertTrue(hookPosition.createOutputCalled);
        hookPosition.close();

         strict.close();
         nonServer.close();
    }

    @Test
    void simpleTypesAndInterfacesLoad() {
        assertNotNull(Configuration.Atomicity.Strict);
        assertNotNull(Configuration.Durability.Loose);
        assertNotNull(Configuration.Isolation.Strict);
        assertNotNull(Configuration.Architecture.Replica);
        assertNotNull(Configuration.Persistance.XStream);

        assertTrue(Serializable.class.isAssignableFrom(AlreadyFrozenException.class));
        assertNotNull(new FileContents());
        assertTrue(Snapshotable.class.isInterface());
        assertTrue(Transactional.class.isAnnotation());
    }
}
