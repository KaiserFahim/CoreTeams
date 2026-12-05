package dev.xf3d3.ultimateteams.core.util;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;

/** Cross-thread per-team gates. Semaphores are intentionally used because callbacks may release on another scheduler thread. */
public final class TeamOperationCoordinator {
    private final ConcurrentHashMap<Integer, Semaphore> gates = new ConcurrentHashMap<>();
    public boolean tryAcquire(int teamId) { return gates.computeIfAbsent(teamId, ignored -> new Semaphore(1)).tryAcquire(); }
    public void release(int teamId) { Semaphore gate=gates.get(teamId); if(gate!=null){gate.release();if(gate.availablePermits()==1&&!gate.hasQueuedThreads())gates.remove(teamId,gate);} }
}
