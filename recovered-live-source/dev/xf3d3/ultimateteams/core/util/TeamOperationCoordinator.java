/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.util;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;

public final class TeamOperationCoordinator {
    private final ConcurrentHashMap<Integer, Semaphore> gates = new ConcurrentHashMap();

    public boolean tryAcquire(int teamId) {
        return this.gates.computeIfAbsent(teamId, ignored -> new Semaphore(1)).tryAcquire();
    }

    public void release(int teamId) {
        Semaphore gate = this.gates.get(teamId);
        if (gate != null) {
            gate.release();
            if (gate.availablePermits() == 1 && !gate.hasQueuedThreads()) {
                this.gates.remove(teamId, gate);
            }
        }
    }
}

