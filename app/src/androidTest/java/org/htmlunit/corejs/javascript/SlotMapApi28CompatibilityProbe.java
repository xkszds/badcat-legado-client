package org.htmlunit.corejs.javascript;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Device-side regression probes for the exact Badcat-patched HtmlUnit Rhino artifact. */
public final class SlotMapApi28CompatibilityProbe {
    private SlotMapApi28CompatibilityProbe() {}

    private static final class TestObject extends ScriptableObject {
        @Override
        public String getClassName() {
            return "slot-map-api28-probe";
        }
    }

    @SuppressWarnings("unchecked")
    public static void verifyPropertyPromotionAndVisibility() {
        TestObject owner = new TestObject();
        owner.setMap((SlotMap<Scriptable>) SlotMapOwner.THREAD_SAFE_EMPTY_SLOT_MAP);
        owner.put("alpha", owner, 1);
        owner.put("beta", owner, 2);
        owner.put("gamma", owner, 3);
        if (Context.toNumber(owner.get("alpha", owner)) != 1.0
                || Context.toNumber(owner.get("beta", owner)) != 2.0
                || Context.toNumber(owner.get("gamma", owner)) != 3.0) {
            throw new AssertionError("SlotMap promotion lost a property value");
        }
    }

    @SuppressWarnings("unchecked")
    public static void verifyWitnessAndMismatch() {
        TestObject owner = new TestObject();
        SlotMap<Scriptable> initial =
                (SlotMap<Scriptable>) SlotMapOwner.THREAD_SAFE_EMPTY_SLOT_MAP;
        SlotMap<Scriptable> replacement = new ThreadSafeEmbeddedSlotMap<>();
        owner.setMap(initial);

        if (SlotMapOwner.ThreadedAccess.checkAndReplaceMap(owner, initial, replacement) != initial) {
            throw new AssertionError("successful compare-exchange must return the old-map witness");
        }
        if (owner.getMap() != replacement) {
            throw new AssertionError("successful compare-exchange did not publish replacement");
        }

        SlotMap<Scriptable> unused = new ThreadSafeEmbeddedSlotMap<>();
        if (SlotMapOwner.ThreadedAccess.checkAndReplaceMap(owner, initial, unused) != replacement) {
            throw new AssertionError("mismatch must return the current-map witness");
        }
        if (owner.getMap() != replacement) {
            throw new AssertionError("mismatch must not replace current map");
        }
    }

    @SuppressWarnings("unchecked")
    public static void verifyContendedPromotion() throws Exception {
        TestObject owner = new TestObject();
        SlotMap<Scriptable> initial =
                (SlotMap<Scriptable>) SlotMapOwner.THREAD_SAFE_EMPTY_SLOT_MAP;
        owner.setMap(initial);

        int count = 16;
        ExecutorService pool = Executors.newFixedThreadPool(count);
        CountDownLatch ready = new CountDownLatch(count);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<SlotMap<Scriptable>>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < count; i++) {
                SlotMap<Scriptable> candidate = new ThreadSafeEmbeddedSlotMap<>();
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new AssertionError("contended start gate timed out");
                    }
                    return SlotMapOwner.ThreadedAccess.checkAndReplaceMap(owner, initial, candidate);
                }));
            }
            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError("workers did not become ready");
            }
            start.countDown();

            List<SlotMap<Scriptable>> witnesses = new ArrayList<>();
            for (Future<SlotMap<Scriptable>> future : futures) {
                witnesses.add(future.get(10, TimeUnit.SECONDS));
            }
            SlotMap<Scriptable> winner = owner.getMap();
            if (winner == initial) {
                throw new AssertionError("no candidate won promotion");
            }
            long winners = witnesses.stream().filter(value -> value == initial).count();
            if (winners != 1) {
                throw new AssertionError("expected exactly one winner, got " + winners);
            }
            for (SlotMap<Scriptable> witness : witnesses) {
                if (witness != initial && witness != winner) {
                    throw new AssertionError("loser did not observe the winning map");
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
