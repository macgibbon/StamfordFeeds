package com.gmail.macgibbon.david.prevayler;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.Serializable;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PrevaylerIntegrationTest {

    @TempDir
    File tempRoot;

    interface CounterService extends Serializable {
        @Transactional
        int add(int value);

        @Transactional
        void failTx();

        int get();

        void setName(String name);

        String getName();

        void failDirect();

		@Transactional
		void failError();
    }

    static class CounterModel implements CounterService {
        private static final long serialVersionUID = 1L;
        int count;
        String name = "";

        @Override
        public int add(int value) {
            count += value;
            return count;
        }

        @Override
        public void failTx() {
            throw new IllegalStateException("boom");
        }

        @Override
        public int get() {
            return count;
        }

        @Override
        public void setName(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public void failDirect() {
            throw new IllegalArgumentException("direct-fail");
        }

		@Override
		public void failError() {
			throw new AssertionError("error-fail");
		}
    }

    static class EvalTarget {
        public String eval(Transaction tx) {
            return tx.name + ":" + tx.args.length;
        }
    }

    static class ExposedPrevayler extends Prevayler {
        ExposedPrevayler(Object originalModel, File dataDir, Journaler journaler, Snapshotter snapshotter,
                         Configuration.Isolation isolation, Configuration.Atomicity atomicity) throws Exception {
            super(originalModel, dataDir, journaler, snapshotter, isolation, atomicity);
        }

        Object callEvaluate(Transaction tx) throws Exception {
            return evaluate(tx);
        }
    }

    static class TestJournaler extends JavaJournaler {
        private final HashMap<String, Class<?>> aliasMap;

        TestJournaler(File dir, Configuration.Durability durability, Configuration.Architecture architecture) {
            super(dir, durability, architecture);
            this.aliasMap = new HashMap<String, Class<?>>();
        }

        // Matches Prevayler.rewriteTransactionList reflective constructor signature.
        public TestJournaler(File dir, Configuration.Durability durability, HashMap<String, Class<?>> aliases,
                             Configuration.Architecture architecture) {
            super(dir, durability, architecture);
            this.aliasMap = aliases;
        }

        @Override
        public synchronized HashMap<String, Class<?>> aliases() {
            return aliasMap;
        }
    }

    @Test
    void proxyInvocationPersistenceAndRecoveryWork() throws Exception {
        File dataDir = new File(tempRoot, "data");
        TestJournaler journaler = new TestJournaler(dataDir, Configuration.Durability.Strict, Configuration.Architecture.Server);
        JavaSnapshotter snapshotter = new JavaSnapshotter(dataDir);

        ExposedPrevayler p = new ExposedPrevayler(new CounterModel(), dataDir, journaler, snapshotter,
                Configuration.Isolation.Loose, Configuration.Atomicity.Strict);

        CounterService service = (CounterService) p.getProxy();
        Snapshotable snapshotable = (Snapshotable) service;

        assertEquals(2, service.add(2));
        Object firstTrialModel = p.trialModel;
        assertNotNull(firstTrialModel);
        assertEquals(3, service.add(1));
        assertSame(firstTrialModel, p.trialModel);
         assertEquals(3, service.get());

        // Non-transactional path
        service.setName("x");
        assertEquals("x", service.getName());

        assertTrue(p.sequence() >= 2L);
        snapshotable.snapshot();
        assertEquals(dataDir, snapshotable.dataDir());
        assertNotNull(snapshotable.model());

        ConfigurationStore cfg = p.configuration();
        assertEquals(Configuration.Isolation.Loose, cfg.isolation);

        assertEquals("Not implemented - evaluate method not available",
                p.callEvaluate(new Transaction("t", new Object[] {})));

        EvalTarget target = new EvalTarget();
        Method evalMethod = EvalTarget.class.getMethod("eval", Transaction.class);
        p.setEvaluator(target, evalMethod);
        assertEquals("t:1", p.callEvaluate(new Transaction("t", new Object[] { 1 })));

        assertThrows(IllegalStateException.class, service::failTx);
        assertThrows(IllegalArgumentException.class, service::failDirect);
        assertThrows(AssertionError.class, service::failError);

        Transaction warm = p.getWarmTx(1L);
        assertNotNull(warm);

        ArrayList<TransactionTuple> txList = p.getTransactionList();
        assertFalse(txList.isEmpty());

        p.rewriteTransactionList(txList, 1L);

        // Create another journal file and then archive from low sequence.
        TestJournaler journaler2 = new TestJournaler(dataDir, Configuration.Durability.Strict, Configuration.Architecture.Server);
        JavaSnapshotter snapshotter2 = new JavaSnapshotter(dataDir);
        Prevayler p2 = new Prevayler(new CounterModel(), dataDir, journaler2, snapshotter2,
                Configuration.Isolation.Strict, Configuration.Atomicity.Loose);
        CounterService service2 = (CounterService) p2.getProxy();
        service2.add(5);
        p2.archiveJournals(1L);

        File attic = new File(dataDir.getParentFile(), "ATTIC");
        assertTrue(attic.exists());
        assertTrue(attic.isDirectory());
        assertTrue(attic.listFiles().length >= 1);

        p2.close();

        // Recover from snapshot+journal
        TestJournaler recoverJournaler = new TestJournaler(dataDir, Configuration.Durability.Strict, Configuration.Architecture.Server);
        JavaSnapshotter recoverSnapshotter = new JavaSnapshotter(dataDir);
        Prevayler recovered = new Prevayler(new CounterModel(), dataDir, recoverJournaler, recoverSnapshotter,
                Configuration.Isolation.Strict, Configuration.Atomicity.Loose);
        CounterService recoveredService = (CounterService) recovered.getProxy();
        assertTrue(recoveredService.get() >= 2);

        FileInfo[] frozen = recovered.getFrozenFileNames();
        assertNotNull(frozen);

        if (frozen.length > 0) {
            File fetched = recovered.getFrozenFile(frozen[0].name);
            assertNotNull(fetched);
        }

        recovered.close();
    }

    @Test
    void loadModelHandlesMissingJournal() throws Exception {
        File dataDir = new File(tempRoot, "missing-journal-data");
        Files.createDirectories(dataDir.toPath());

        // Write one snapshot and no journal; constructor path catches FileNotFoundException.
        JavaSnapshotter snapshotter = new JavaSnapshotter(dataDir);
        CounterModel model = new CounterModel();
        model.add(3);
        snapshotter.write(model, 10L);

        TestJournaler journaler = new TestJournaler(dataDir, Configuration.Durability.Strict, Configuration.Architecture.Server);
        Prevayler p = new Prevayler(new CounterModel(), dataDir, journaler, snapshotter,
                Configuration.Isolation.Strict, Configuration.Atomicity.Loose);

        CounterService proxy = (CounterService) p.getProxy();
        assertEquals(3, proxy.get());

        ArrayList<TransactionTuple> noJournals = p.getTransactionList();
        assertTrue(noJournals.isEmpty());
         p.close();
    }

    @Test
    void localInvokeAndTrialInvokeErrorPathAreCovered() throws Exception {
        File dataDir = new File(tempRoot, "local-invoke-data");
        TestJournaler journaler = new TestJournaler(dataDir, Configuration.Durability.Strict, Configuration.Architecture.Server);
        JavaSnapshotter snapshotter = new JavaSnapshotter(dataDir);

        ExposedPrevayler p = new ExposedPrevayler(new CounterModel(), dataDir, journaler, snapshotter,
                Configuration.Isolation.Strict, Configuration.Atomicity.Strict);

        Method add = CounterModel.class.getMethod("add", int.class);
        p.localInvoke(add, new Object[] { 4 });
        CounterModel model = (CounterModel) p.model();
        assertEquals(4, model.get());

        Method trialInvoke = Prevayler.class.getDeclaredMethod("trialInvoke", Method.class, Object[].class);
        trialInvoke.setAccessible(true);
        try {
            trialInvoke.invoke(p, add, new Object[] { new Object[] { "bad-type" } });
            fail("Expected reflective invocation to fail for bad argument type");
        } catch (java.lang.reflect.InvocationTargetException expected) {
            assertTrue(expected.getCause() instanceof IllegalArgumentException);
        }

        assertNull(p.trialModel);
        p.close();
    }

    @Test
    void recoveryHandlesFailingJournaledTransaction() throws Exception {
        File dataDir = new File(tempRoot, "recover-failing-tx");
        Files.createDirectories(dataDir.toPath());

        JavaSnapshotter snapshotter = new JavaSnapshotter(dataDir);
        snapshotter.write(new CounterModel(), 1L);

        TestJournaler writer = new TestJournaler(dataDir, Configuration.Durability.Strict, Configuration.Architecture.Server);
        writer.journal(new Transaction("failDirect", new Object[] {}), 2L);
        writer.close();

        TestJournaler reader = new TestJournaler(dataDir, Configuration.Durability.Strict, Configuration.Architecture.Server);
        Prevayler recovered = new Prevayler(new CounterModel(), dataDir, reader, snapshotter,
                Configuration.Isolation.Strict, Configuration.Atomicity.Loose);

        CounterService service = (CounterService) recovered.getProxy();
        assertEquals(0, service.get());
        recovered.close();
    }
}