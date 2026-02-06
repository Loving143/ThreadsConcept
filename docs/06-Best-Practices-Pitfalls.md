# Best Practices and Common Pitfalls

## Table of Contents
1. [Threading Best Practices](#threading-best-practices)
2. [Common Threading Pitfalls](#common-threading-pitfalls)
3. [Deadlock Prevention](#deadlock-prevention)
4. [Performance Optimization](#performance-optimization)
5. [Testing Concurrent Code](#testing-concurrent-code)
6. [Debugging Techniques](#debugging-techniques)
7. [Design Patterns for Concurrency](#design-patterns-for-concurrency)

## Threading Best Practices

### 1. Prefer Immutability

Immutable objects are inherently thread-safe and eliminate many concurrency issues.

```java
// Good: Immutable class
public final class ImmutablePoint {
    private final int x;
    private final int y;
    
    public ImmutablePoint(int x, int y) {
        this.x = x;
        this.y = y;
    }
    
    public int getX() { return x; }
    public int getY() { return y; }
    
    public ImmutablePoint move(int dx, int dy) {
        return new ImmutablePoint(x + dx, y + dy); // Return new instance
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof ImmutablePoint)) return false;
        ImmutablePoint other = (ImmutablePoint) obj;
        return x == other.x && y == other.y;
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }
}

// Bad: Mutable class requiring synchronization
public class MutablePoint {
    private int x;
    private int y;
    
    public synchronized void setX(int x) { this.x = x; }
    public synchronized void setY(int y) { this.y = y; }
    public synchronized int getX() { return x; }
    public synchronized int getY() { return y; }
    
    // Race condition: x and y might be inconsistent
    public synchronized void move(int dx, int dy) {
        x += dx; // Another thread might read here
        y += dy;
    }
}
```

### 2. Use Thread-Safe Collections

```java
import java.util.concurrent.*;

public class CollectionBestPractices {
    
    // Good: Use concurrent collections
    private final Map<String, Integer> concurrentMap = new ConcurrentHashMap<>();
    private final List<String> copyOnWriteList = new CopyOnWriteArrayList<>();
    private final BlockingQueue<Task> taskQueue = new LinkedBlockingQueue<>();
    
    // Avoid: Synchronized wrappers (poor performance)
    private final Map<String, Integer> syncMap = Collections.synchronizedMap(new HashMap<>());
    
    public void demonstrateGoodPractices() {
        // Concurrent collections handle synchronization internally
        concurrentMap.put("key", 1);
        concurrentMap.computeIfAbsent("key2", k -> k.length());
        
        // Safe iteration without external synchronization
        for (Map.Entry<String, Integer> entry : concurrentMap.entrySet()) {
            System.out.println(entry.getKey() + ": " + entry.getValue());
        }
        
        // CopyOnWriteArrayList is perfect for read-heavy scenarios
        copyOnWriteList.add("item");
        for (String item : copyOnWriteList) { // Safe iteration
            System.out.println(item);
        }
    }
    
    public void demonstratePoorPractices() {
        // Poor: Manual synchronization required for iteration
        synchronized (syncMap) {
            for (Map.Entry<String, Integer> entry : syncMap.entrySet()) {
                System.out.println(entry.getKey() + ": " + entry.getValue());
            }
        }
    }
}
```

### 3. Use Executor Framework Instead of Raw Threads

```java
import java.util.concurrent.*;

public class ExecutorBestPractices {
    
    // Good: Use thread pools
    public void goodThreadManagement() {
        ExecutorService executor = Executors.newFixedThreadPool(4);
        
        try {
            // Submit tasks to thread pool
            for (int i = 0; i < 100; i++) {
                final int taskId = i;
                executor.submit(() -> {
                    processTask(taskId);
                });
            }
        } finally {
            // Always shutdown executor
            shutdownExecutorGracefully(executor);
        }
    }
    
    // Bad: Creating threads manually
    public void poorThreadManagement() {
        for (int i = 0; i < 100; i++) {
            final int taskId = i;
            new Thread(() -> {
                processTask(taskId); // Creates 100 threads!
            }).start();
        }
    }
    
    private void shutdownExecutorGracefully(ExecutorService executor) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                executor.shutdownNow();
                if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                    System.err.println("Executor did not terminate");
                }
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
    
    private void processTask(int taskId) {
        // Simulate task processing
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

### 4. Handle InterruptedException Properly

```java
public class InterruptionBestPractices {
    
    // Good: Proper interruption handling
    public void goodInterruptionHandling() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                // Do work
                Thread.sleep(1000);
            }
        } catch (InterruptedException e) {
            // Restore interrupt status
            Thread.currentThread().interrupt();
            // Clean up resources
            cleanup();
            return;
        }
    }
    
    // Bad: Ignoring interruption
    public void poorInterruptionHandling() {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            // Bad: Ignoring the interruption
        }
        
        // Bad: Not checking interrupt status in loops
        while (true) {
            // This loop cannot be interrupted
            doWork();
        }
    }
    
    // Good: Propagating interruption
    public void methodThatCanBeInterrupted() throws InterruptedException {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            // Clean up if necessary
            cleanup();
            // Propagate the interruption
            throw e;
        }
    }
    
    private void cleanup() {
        // Cleanup resources
    }
    
    private void doWork() {
        // Simulate work
    }
}
```

### 5. Minimize Synchronization Scope

```java
public class SynchronizationBestPractices {
    private final Object lock = new Object();
    private int counter = 0;
    private final List<String> items = new ArrayList<>();
    
    // Good: Minimize synchronized block
    public void goodSynchronization() {
        // Prepare data outside synchronized block
        String newItem = prepareItem();
        
        synchronized (lock) {
            // Only critical section is synchronized
            counter++;
            items.add(newItem);
        }
        
        // Post-processing outside synchronized block
        logOperation();
    }
    
    // Bad: Entire method synchronized
    public synchronized void poorSynchronization() {
        // Expensive operation in synchronized method
        String newItem = prepareItem(); // Should be outside
        
        counter++;
        items.add(newItem);
        
        // Another expensive operation
        logOperation(); // Should be outside
    }
    
    // Good: Use specific locks for different resources
    private final Object counterLock = new Object();
    private final Object itemsLock = new Object();
    
    public void finegrainedLocking() {
        synchronized (counterLock) {
            counter++;
        }
        
        String newItem = prepareItem();
        
        synchronized (itemsLock) {
            items.add(newItem);
        }
    }
    
    private String prepareItem() {
        // Simulate expensive operation
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return "item-" + System.currentTimeMillis();
    }
    
    private void logOperation() {
        // Simulate logging
        System.out.println("Operation completed");
    }
}
```

## Common Threading Pitfalls

### 1. Race Conditions

```java
public class RaceConditionPitfalls {
    private int counter = 0;
    
    // Pitfall: Non-atomic operations
    public void incrementCounter() {
        counter++; // Read, increment, write - not atomic!
    }
    
    // Solution: Use synchronization or atomic classes
    public synchronized void safeIncrementCounter() {
        counter++;
    }
    
    // Or use atomic classes
    private final AtomicInteger atomicCounter = new AtomicInteger(0);
    
    public void atomicIncrement() {
        atomicCounter.incrementAndGet();
    }
    
    // Pitfall: Check-then-act race condition
    private final Map<String, Integer> map = new ConcurrentHashMap<>();
    
    public void badCheckThenAct(String key) {
        if (!map.containsKey(key)) { // Check
            map.put(key, 1); // Act - another thread might have added the key!
        }
    }
    
    // Solution: Use atomic operations
    public void goodCheckThenAct(String key) {
        map.putIfAbsent(key, 1); // Atomic check-then-act
    }
}
```

### 2. Deadlocks

```java
public class DeadlockPitfalls {
    private final Object lock1 = new Object();
    private final Object lock2 = new Object();
    
    // Pitfall: Inconsistent lock ordering
    public void method1() {
        synchronized (lock1) {
            synchronized (lock2) {
                // Do work
            }
        }
    }
    
    public void method2() {
        synchronized (lock2) { // Different order!
            synchronized (lock1) {
                // Do work - potential deadlock
            }
        }
    }
    
    // Solution: Consistent lock ordering
    public void safeMethod1() {
        synchronized (lock1) { // Always acquire lock1 first
            synchronized (lock2) {
                // Do work
            }
        }
    }
    
    public void safeMethod2() {
        synchronized (lock1) { // Same order as safeMethod1
            synchronized (lock2) {
                // Do work - no deadlock possible
            }
        }
    }
    
    // Solution: Use timeout with tryLock
    private final Lock lockA = new ReentrantLock();
    private final Lock lockB = new ReentrantLock();
    
    public boolean tryBothLocks() throws InterruptedException {
        boolean lockAcquired = false;
        try {
            lockAcquired = lockA.tryLock(1, TimeUnit.SECONDS);
            if (lockAcquired) {
                if (lockB.tryLock(1, TimeUnit.SECONDS)) {
                    try {
                        // Do work with both locks
                        return true;
                    } finally {
                        lockB.unlock();
                    }
                }
            }
        } finally {
            if (lockAcquired) {
                lockA.unlock();
            }
        }
        return false; // Could not acquire both locks
    }
}
```

### 3. Memory Visibility Issues

```java
public class VisibilityPitfalls {
    private boolean flag = false;
    private int data = 0;
    
    // Pitfall: Changes might not be visible to other threads
    public void writer() {
        data = 42;
        flag = true; // Other threads might not see this change
    }
    
    public void reader() {
        while (!flag) {
            // Might loop forever if flag change is not visible
        }
        // Might see flag=true but data=0 due to reordering
        System.out.println("Data: " + data);
    }
    
    // Solution: Use volatile
    private volatile boolean volatileFlag = false;
    private int volatileData = 0;
    
    public void volatileWriter() {
        volatileData = 42;
        volatileFlag = true; // Guarantees visibility of all previous writes
    }
    
    public void volatileReader() {
        while (!volatileFlag) {
            // Will eventually see the flag change
        }
        // Guaranteed to see volatileData = 42
        System.out.println("Data: " + volatileData);
    }
    
    // Solution: Use synchronization
    private final Object lock = new Object();
    private boolean syncFlag = false;
    private int syncData = 0;
    
    public void synchronizedWriter() {
        synchronized (lock) {
            syncData = 42;
            syncFlag = true;
        }
    }
    
    public void synchronizedReader() {
        while (true) {
            synchronized (lock) {
                if (syncFlag) {
                    System.out.println("Data: " + syncData);
                    break;
                }
            }
        }
    }
}
```

### 4. Improper Use of wait/notify

```java
public class WaitNotifyPitfalls {
    private boolean condition = false;
    private final Object lock = new Object();
    
    // Pitfall: Using if instead of while
    public void badWaitPattern() throws InterruptedException {
        synchronized (lock) {
            if (!condition) { // Wrong: should be while
                lock.wait(); // Spurious wakeups can cause problems
            }
            // Process - might execute even if condition is false
        }
    }
    
    // Solution: Always use while loop
    public void goodWaitPattern() throws InterruptedException {
        synchronized (lock) {
            while (!condition) { // Correct: handles spurious wakeups
                lock.wait();
            }
            // Process - guaranteed that condition is true
        }
    }
    
    // Pitfall: Calling notify without holding the lock
    public void badNotify() {
        condition = true;
        lock.notify(); // IllegalMonitorStateException!
    }
    
    // Solution: Always hold the lock when calling notify
    public void goodNotify() {
        synchronized (lock) {
            condition = true;
            lock.notify(); // Correct
        }
    }
    
    // Pitfall: Using notify instead of notifyAll
    public void riskyNotify() {
        synchronized (lock) {
            condition = true;
            lock.notify(); // Only wakes up one thread
        }
    }
    
    // Solution: Use notifyAll unless you're sure only one thread should wake up
    public void safeNotify() {
        synchronized (lock) {
            condition = true;
            lock.notifyAll(); // Wakes up all waiting threads
        }
    }
}
```

## Deadlock Prevention

### Deadlock Detection and Prevention Strategies

```java
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.TimeUnit;

public class DeadlockPrevention {
    
    // Strategy 1: Lock ordering
    private static final Object lock1 = new Object();
    private static final Object lock2 = new Object();
    
    public void consistentOrdering1() {
        synchronized (lock1) {
            synchronized (lock2) {
                // Work
            }
        }
    }
    
    public void consistentOrdering2() {
        synchronized (lock1) { // Same order
            synchronized (lock2) {
                // Work
            }
        }
    }
    
    // Strategy 2: Lock timeout
    private final Lock lockA = new ReentrantLock();
    private final Lock lockB = new ReentrantLock();
    
    public boolean tryWithTimeout() throws InterruptedException {
        if (lockA.tryLock(1, TimeUnit.SECONDS)) {
            try {
                if (lockB.tryLock(1, TimeUnit.SECONDS)) {
                    try {
                        // Do work
                        return true;
                    } finally {
                        lockB.unlock();
                    }
                }
            } finally {
                lockA.unlock();
            }
        }
        return false; // Could not acquire locks
    }
    
    // Strategy 3: Single lock for related operations
    private final Object singleLock = new Object();
    private int resource1 = 0;
    private int resource2 = 0;
    
    public void useSingleLock() {
        synchronized (singleLock) {
            // Access both resources under single lock
            resource1++;
            resource2++;
        }
    }
    
    // Strategy 4: Lock-free programming
    private final AtomicInteger atomicResource1 = new AtomicInteger(0);
    private final AtomicInteger atomicResource2 = new AtomicInteger(0);
    
    public void lockFreeAccess() {
        atomicResource1.incrementAndGet();
        atomicResource2.incrementAndGet();
        // No locks, no deadlock possible
    }
    
    // Deadlock detection utility
    public static class DeadlockDetector {
        public static void detectDeadlocks() {
            ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
            long[] deadlockedThreads = threadBean.findDeadlockedThreads();
            
            if (deadlockedThreads != null) {
                ThreadInfo[] threadInfos = threadBean.getThreadInfo(deadlockedThreads);
                System.out.println("Deadlock detected!");
                
                for (ThreadInfo threadInfo : threadInfos) {
                    System.out.println("Thread: " + threadInfo.getThreadName());
                    System.out.println("Blocked on: " + threadInfo.getLockName());
                    System.out.println("Owned by: " + threadInfo.getLockOwnerName());
                }
            }
        }
    }
}
```

## Performance Optimization

### Threading Performance Best Practices

```java
import java.util.concurrent.*;
import java.util.concurrent.atomic.LongAdder;

public class PerformanceOptimization {
    
    // Optimization 1: Use appropriate thread pool size
    public ExecutorService createOptimalThreadPool() {
        int cores = Runtime.getRuntime().availableProcessors();
        
        // CPU-intensive tasks: cores or cores + 1
        ExecutorService cpuIntensivePool = Executors.newFixedThreadPool(cores);
        
        // I/O-intensive tasks: more threads (2 * cores or higher)
        ExecutorService ioIntensivePool = Executors.newFixedThreadPool(cores * 2);
        
        // Custom pool with monitoring
        return new ThreadPoolExecutor(
            cores,                          // core pool size
            cores * 2,                      // maximum pool size
            60L, TimeUnit.SECONDS,          // keep alive time
            new LinkedBlockingQueue<>(100), // bounded queue
            new ThreadFactory() {
                private int threadCount = 0;
                @Override
                public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "OptimizedWorker-" + (++threadCount));
                    t.setDaemon(false);
                    return t;
                }
            },
            new ThreadPoolExecutor.CallerRunsPolicy() // rejection policy
        );
    }
    
    // Optimization 2: Use LongAdder for high-contention counters
    private final LongAdder highContentionCounter = new LongAdder();
    private final AtomicLong lowContentionCounter = new AtomicLong();
    
    public void demonstrateCounterPerformance() throws InterruptedException {
        int numThreads = 100;
        int incrementsPerThread = 10000;
        
        // Test LongAdder
        long start = System.currentTimeMillis();
        testCounter(numThreads, incrementsPerThread, () -> highContentionCounter.increment());
        long longAdderTime = System.currentTimeMillis() - start;
        
        // Test AtomicLong
        start = System.currentTimeMillis();
        testCounter(numThreads, incrementsPerThread, () -> lowContentionCounter.incrementAndGet());
        long atomicLongTime = System.currentTimeMillis() - start;
        
        System.out.println("LongAdder time: " + longAdderTime + "ms");
        System.out.println("AtomicLong time: " + atomicLongTime + "ms");
        System.out.println("LongAdder sum: " + highContentionCounter.sum());
        System.out.println("AtomicLong value: " + lowContentionCounter.get());
    }
    
    private void testCounter(int numThreads, int incrementsPerThread, Runnable incrementTask) 
            throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch latch = new CountDownLatch(numThreads);
        
        for (int i = 0; i < numThreads; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < incrementsPerThread; j++) {
                        incrementTask.run();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await();
        executor.shutdown();
    }
    
    // Optimization 3: Reduce lock contention
    public static class OptimizedCache<K, V> {
        private final int numSegments = 16;
        private final ConcurrentHashMap<K, V>[] segments;
        
        @SuppressWarnings("unchecked")
        public OptimizedCache() {
            segments = new ConcurrentHashMap[numSegments];
            for (int i = 0; i < numSegments; i++) {
                segments[i] = new ConcurrentHashMap<>();
            }
        }
        
        private int getSegmentIndex(K key) {
            return Math.abs(key.hashCode()) % numSegments;
        }
        
        public V get(K key) {
            return segments[getSegmentIndex(key)].get(key);
        }
        
        public V put(K key, V value) {
            return segments[getSegmentIndex(key)].put(key, value);
        }
        
        public V remove(K key) {
            return segments[getSegmentIndex(key)].remove(key);
        }
    }
    
    // Optimization 4: Use ThreadLocal for expensive-to-create objects
    private static final ThreadLocal<StringBuilder> stringBuilderCache = 
        ThreadLocal.withInitial(() -> new StringBuilder(1024));
    
    public String buildString(String... parts) {
        StringBuilder sb = stringBuilderCache.get();
        sb.setLength(0); // Reset for reuse
        
        for (String part : parts) {
            sb.append(part);
        }
        
        return sb.toString();
    }
    
    // Optimization 5: Batch operations to reduce synchronization overhead
    public static class BatchProcessor<T> {
        private final BlockingQueue<T> queue = new LinkedBlockingQueue<>();
        private final int batchSize;
        private final Consumer<List<T>> batchProcessor;
        
        public BatchProcessor(int batchSize, Consumer<List<T>> batchProcessor) {
            this.batchSize = batchSize;
            this.batchProcessor = batchProcessor;
            startProcessorThread();
        }
        
        public void submit(T item) throws InterruptedException {
            queue.put(item);
        }
        
        private void startProcessorThread() {
            Thread processor = new Thread(() -> {
                List<T> batch = new ArrayList<>(batchSize);
                
                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        T item = queue.take();
                        batch.add(item);
                        
                        // Drain additional items up to batch size
                        queue.drainTo(batch, batchSize - batch.size());
                        
                        if (batch.size() >= batchSize || queue.isEmpty()) {
                            batchProcessor.accept(new ArrayList<>(batch));
                            batch.clear();
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "BatchProcessor");
            
            processor.setDaemon(true);
            processor.start();
        }
    }
}
```

## Testing Concurrent Code

### Strategies for Testing Multi-threaded Code

```java
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class ConcurrentTesting {
    
    // Test 1: Stress testing with multiple threads
    public void stressTestCounter() throws InterruptedException {
        final Counter counter = new Counter();
        final int numThreads = 10;
        final int incrementsPerThread = 10000;
        final ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        final CountDownLatch latch = new CountDownLatch(numThreads);
        
        for (int i = 0; i < numThreads; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < incrementsPerThread; j++) {
                        counter.increment();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await();
        executor.shutdown();
        
        int expectedValue = numThreads * incrementsPerThread;
        int actualValue = counter.getValue();
        
        System.out.println("Expected: " + expectedValue + ", Actual: " + actualValue);
        assert actualValue == expectedValue : "Counter value is incorrect";
    }
    
    // Test 2: Testing for race conditions
    public void testRaceConditions() throws InterruptedException {
        final RaceConditionExample example = new RaceConditionExample();
        final int numIterations = 1000;
        
        for (int iteration = 0; iteration < numIterations; iteration++) {
            example.reset();
            
            Thread thread1 = new Thread(example::increment);
            Thread thread2 = new Thread(example::increment);
            
            thread1.start();
            thread2.start();
            
            thread1.join();
            thread2.join();
            
            if (example.getValue() != 2) {
                System.out.println("Race condition detected at iteration " + iteration);
                System.out.println("Expected: 2, Actual: " + example.getValue());
                break;
            }
        }
    }
    
    // Test 3: Testing deadlock scenarios
    public void testDeadlockPrevention() throws InterruptedException {
        final DeadlockExample deadlockExample = new DeadlockExample();
        final int numThreads = 10;
        final ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        final CountDownLatch latch = new CountDownLatch(numThreads);
        
        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < numThreads; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    if (threadId % 2 == 0) {
                        deadlockExample.method1();
                    } else {
                        deadlockExample.method2();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        // Wait with timeout to detect deadlock
        boolean completed = latch.await(5, TimeUnit.SECONDS);
        long endTime = System.currentTimeMillis();
        
        executor.shutdownNow();
        
        if (!completed) {
            System.out.println("Potential deadlock detected - test did not complete within timeout");
        } else {
            System.out.println("No deadlock detected - test completed in " + 
                (endTime - startTime) + "ms");
        }
    }
    
    // Test 4: Performance comparison testing
    public void performanceComparisonTest() throws InterruptedException {
        final int numThreads = 8;
        final int operationsPerThread = 100000;
        
        // Test synchronized counter
        long syncTime = timeCounterTest(new SynchronizedCounter(), numThreads, operationsPerThread);
        
        // Test atomic counter
        long atomicTime = timeCounterTest(new AtomicCounter(), numThreads, operationsPerThread);
        
        System.out.println("Synchronized counter: " + syncTime + "ms");
        System.out.println("Atomic counter: " + atomicTime + "ms");
        System.out.println("Atomic is " + (double)syncTime / atomicTime + "x faster");
    }
    
    private long timeCounterTest(CounterInterface counter, int numThreads, int operationsPerThread) 
            throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch latch = new CountDownLatch(numThreads);
        
        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < numThreads; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < operationsPerThread; j++) {
                        counter.increment();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await();
        long endTime = System.currentTimeMillis();
        
        executor.shutdown();
        
        return endTime - startTime;
    }
    
    // Helper classes for testing
    static class Counter {
        private int value = 0;
        
        public synchronized void increment() {
            value++;
        }
        
        public synchronized int getValue() {
            return value;
        }
    }
    
    static class RaceConditionExample {
        private volatile int value = 0;
        
        public void increment() {
            value++; // Race condition here
        }
        
        public int getValue() {
            return value;
        }
        
        public void reset() {
            value = 0;
        }
    }
    
    interface CounterInterface {
        void increment();
        int getValue();
    }
    
    static class SynchronizedCounter implements CounterInterface {
        private int count = 0;
        
        @Override
        public synchronized void increment() {
            count++;
        }
        
        @Override
        public synchronized int getValue() {
            return count;
        }
    }
    
    static class AtomicCounter implements CounterInterface {
        private final AtomicInteger count = new AtomicInteger(0);
        
        @Override
        public void increment() {
            count.incrementAndGet();
        }
        
        @Override
        public int getValue() {
            return count.get();
        }
    }
}
```

## Debugging Techniques

### Tools and Techniques for Debugging Concurrent Code

```java
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.concurrent.locks.ReentrantLock;

public class DebuggingTechniques {
    
    // Technique 1: Thread dumps and analysis
    public static void printThreadDump() {
        ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
        ThreadInfo[] threadInfos = threadMXBean.dumpAllThreads(true, true);
        
        for (ThreadInfo threadInfo : threadInfos) {
            System.out.println("Thread: " + threadInfo.getThreadName());
            System.out.println("State: " + threadInfo.getThreadState());
            
            if (threadInfo.getLockName() != null) {
                System.out.println("Blocked on: " + threadInfo.getLockName());
                System.out.println("Blocked by: " + threadInfo.getLockOwnerName());
            }
            
            StackTraceElement[] stackTrace = threadInfo.getStackTrace();
            for (StackTraceElement element : stackTrace) {
                System.out.println("  " + element);
            }
            System.out.println();
        }
    }
    
    // Technique 2: Logging with thread information
    public static void logWithThreadInfo(String message) {
        Thread currentThread = Thread.currentThread();
        System.out.printf("[%s] %s: %s%n", 
            new java.util.Date(), 
            currentThread.getName(), 
            message);
    }
    
    // Technique 3: Instrumented locks for debugging
    public static class DebuggingLock extends ReentrantLock {
        private final String name;
        
        public DebuggingLock(String name) {
            this.name = name;
        }
        
        @Override
        public void lock() {
            logWithThreadInfo("Attempting to acquire lock: " + name);
            super.lock();
            logWithThreadInfo("Acquired lock: " + name);
        }
        
        @Override
        public void unlock() {
            logWithThreadInfo("Releasing lock: " + name);
            super.unlock();
        }
        
        @Override
        public boolean tryLock() {
            boolean acquired = super.tryLock();
            logWithThreadInfo("Try lock " + name + ": " + (acquired ? "SUCCESS" : "FAILED"));
            return acquired;
        }
    }
    
    // Technique 4: Deadlock detection
    public static class DeadlockMonitor extends Thread {
        private final ThreadMXBean threadBean;
        private final long checkInterval;
        
        public DeadlockMonitor(long checkIntervalMs) {
            this.threadBean = ManagementFactory.getThreadMXBean();
            this.checkInterval = checkIntervalMs;
            setDaemon(true);
            setName("DeadlockMonitor");
        }
        
        @Override
        public void run() {
            while (!isInterrupted()) {
                long[] deadlockedThreads = threadBean.findDeadlockedThreads();
                
                if (deadlockedThreads != null) {
                    System.err.println("DEADLOCK DETECTED!");
                    ThreadInfo[] threadInfos = threadBean.getThreadInfo(deadlockedThreads);
                    
                    for (ThreadInfo info : threadInfos) {
                        System.err.println("Deadlocked thread: " + info.getThreadName());
                        System.err.println("Blocked on: " + info.getLockName());
                        System.err.println("Owned by: " + info.getLockOwnerName());
                        
                        for (StackTraceElement element : info.getStackTrace()) {
                            System.err.println("  " + element);
                        }
                        System.err.println();
                    }
                    
                    // Optionally, you could interrupt the deadlocked threads
                    // or take other corrective action
                }
                
                try {
                    Thread.sleep(checkInterval);
                } catch (InterruptedException e) {
                    interrupt();
                }
            }
        }
    }
    
    // Technique 5: Performance monitoring
    public static class PerformanceMonitor {
        private final ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        
        public void printThreadCpuUsage() {
            if (threadBean.isThreadCpuTimeSupported()) {
                ThreadInfo[] allThreads = threadBean.dumpAllThreads(false, false);
                
                System.out.println("Thread CPU Usage:");
                for (ThreadInfo info : allThreads) {
                    long cpuTime = threadBean.getThreadCpuTime(info.getThreadId());
                    long userTime = threadBean.getThreadUserTime(info.getThreadId());
                    
                    System.out.printf("Thread %s: CPU=%dms, User=%dms%n",
                        info.getThreadName(),
                        cpuTime / 1_000_000,
                        userTime / 1_000_000);
                }
            }
        }
        
        public void printContentionInfo() {
            if (threadBean.isThreadContentionMonitoringSupported()) {
                threadBean.setThreadContentionMonitoringEnabled(true);
                
                ThreadInfo[] allThreads = threadBean.dumpAllThreads(false, false);
                
                System.out.println("Thread Contention Info:");
                for (ThreadInfo info : allThreads) {
                    System.out.printf("Thread %s: Blocked=%d times (%dms), Waited=%d times (%dms)%n",
                        info.getThreadName(),
                        info.getBlockedCount(),
                        info.getBlockedTime(),
                        info.getWaitedCount(),
                        info.getWaitedTime());
                }
            }
        }
    }
    
    // Example usage
    public static void main(String[] args) {
        // Start deadlock monitor
        DeadlockMonitor monitor = new DeadlockMonitor(1000);
        monitor.start();
        
        // Example of using debugging lock
        DebuggingLock lock1 = new DebuggingLock("Lock1");
        DebuggingLock lock2 = new DebuggingLock("Lock2");
        
        // Create threads that might deadlock
        Thread t1 = new Thread(() -> {
            lock1.lock();
            try {
                Thread.sleep(100);
                lock2.lock();
                try {
                    logWithThreadInfo("Got both locks in t1");
                } finally {
                    lock2.unlock();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                lock1.unlock();
            }
        }, "Thread-1");
        
        Thread t2 = new Thread(() -> {
            lock2.lock();
            try {
                Thread.sleep(100);
                lock1.lock();
                try {
                    logWithThreadInfo("Got both locks in t2");
                } finally {
                    lock1.unlock();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                lock2.unlock();
            }
        }, "Thread-2");
        
        t1.start();
        t2.start();
        
        try {
            t1.join(5000);
            t2.join(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // Print performance info
        PerformanceMonitor perfMonitor = new PerformanceMonitor();
        perfMonitor.printThreadCpuUsage();
        perfMonitor.printContentionInfo();
    }
}
```

## Summary

Following best practices and avoiding common pitfalls is crucial for successful concurrent programming:

**Key Best Practices:**
- Prefer immutability and thread-safe collections
- Use executor framework instead of raw threads
- Handle interruption properly
- Minimize synchronization scope
- Use appropriate synchronization mechanisms

**Common Pitfalls to Avoid:**
- Race conditions in non-atomic operations
- Deadlocks from inconsistent lock ordering
- Memory visibility issues
- Improper use of wait/notify

**Testing and Debugging:**
- Stress test with multiple threads
- Use thread dumps and monitoring tools
- Implement deadlock detection
- Monitor performance and contention

**Performance Optimization:**
- Choose appropriate thread pool sizes
- Use lock-free data structures when possible
- Reduce lock contention
- Batch operations to reduce overhead

By following these guidelines, you can write robust, efficient, and maintainable concurrent Java applications.

Next: [Real-World Examples and Case Studies](07-Real-World-Examples.md)