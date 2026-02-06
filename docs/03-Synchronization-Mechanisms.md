# Synchronization Mechanisms

## Table of Contents
1. [Introduction to Synchronization](#introduction-to-synchronization)
2. [synchronized Keyword](#synchronized-keyword)
3. [Intrinsic Locks (Monitor Locks)](#intrinsic-locks-monitor-locks)
4. [wait(), notify(), and notifyAll()](#wait-notify-and-notifyall)
5. [Lock Interface and ReentrantLock](#lock-interface-and-reentrantlock)
6. [ReadWriteLock](#readwritelock)
7. [Semaphore](#semaphore)
8. [CountDownLatch](#countdownlatch)
9. [CyclicBarrier](#cyclicbarrier)
10. [Exchanger](#exchanger)

## Introduction to Synchronization

Synchronization is the mechanism that ensures thread safety by controlling access to shared resources. It prevents race conditions and maintains data consistency in multi-threaded environments.

### Why Synchronization is Needed

```java
public class UnsynchronizedExample {
    private int counter = 0;
    
    public void increment() {
        counter++; // Not atomic: read, increment, write
    }
    
    public static void main(String[] args) throws InterruptedException {
        UnsynchronizedExample example = new UnsynchronizedExample();
        
        // Create 1000 threads that increment counter
        Thread[] threads = new Thread[1000];
        for (int i = 0; i < 1000; i++) {
            threads[i] = new Thread(example::increment);
        }
        
        for (Thread thread : threads) {
            thread.start();
        }
        
        for (Thread thread : threads) {
            thread.join();
        }
        
        // Expected: 1000, Actual: varies (race condition)
        System.out.println("Counter: " + example.counter);
    }
}
```

## synchronized Keyword

The `synchronized` keyword provides mutual exclusion using intrinsic locks (monitor locks).

### Method-Level Synchronization

```java
public class MethodSynchronization {
    private int counter = 0;
    
    // Synchronized instance method
    public synchronized void increment() {
        counter++; // Now thread-safe
    }
    
    // Synchronized static method
    public static synchronized void staticMethod() {
        // Synchronized on class object
        System.out.println("Static synchronized method");
    }
    
    // Equivalent to synchronized method
    public void incrementEquivalent() {
        synchronized (this) {
            counter++;
        }
    }
}
```

### Block-Level Synchronization

```java
public class BlockSynchronization {
    private int counter = 0;
    private final Object lock = new Object();
    
    public void increment() {
        // Synchronized block with custom lock
        synchronized (lock) {
            counter++;
        }
        
        // Non-synchronized code can run concurrently
        System.out.println("Outside synchronized block");
    }
    
    public void multipleBlocks() {
        synchronized (lock) {
            // Critical section 1
            counter++;
        }
        
        // Non-critical section
        doSomeWork();
        
        synchronized (lock) {
            // Critical section 2
            counter--;
        }
    }
    
    private void doSomeWork() {
        // This can run concurrently with other threads
    }
}
```

### Synchronization Best Practices

```java
public class SynchronizationBestPractices {
    private int data = 0;
    private final Object dataLock = new Object();
    
    // Good: Use private final lock object
    public void goodPractice() {
        synchronized (dataLock) {
            data++;
        }
    }
    
    // Avoid: Synchronizing on this
    public synchronized void avoidThis() {
        data++; // External code can synchronize on this object
    }
    
    // Avoid: Synchronizing on mutable objects
    private String mutableLock = "lock";
    public void avoidMutable() {
        synchronized (mutableLock) { // Bad: mutableLock can change
            data++;
        }
    }
    
    // Good: Minimize synchronized block size
    public void minimizeBlock() {
        // Prepare data outside synchronized block
        int localData = prepareData();
        
        synchronized (dataLock) {
            // Only critical section is synchronized
            data = localData;
        }
        
        // Post-processing outside synchronized block
        postProcess();
    }
    
    private int prepareData() { return 42; }
    private void postProcess() { /* ... */ }
}
```

## Intrinsic Locks (Monitor Locks)

Every Java object has an intrinsic lock (monitor). The `synchronized` keyword uses these locks.

### Lock Acquisition and Release

```java
public class IntrinsicLockDemo {
    private int sharedResource = 0;
    
    public void demonstrateLocking() {
        synchronized (this) {
            // Thread acquires intrinsic lock of 'this' object
            sharedResource++;
            
            // Lock is automatically released when exiting block
        } // Lock released here
    }
    
    // Nested synchronization (reentrant)
    public synchronized void outerMethod() {
        System.out.println("Outer method");
        innerMethod(); // Same thread can acquire lock again
    }
    
    public synchronized void innerMethod() {
        System.out.println("Inner method"); // Reentrant lock
    }
}
```

### Deadlock Example and Prevention

```java
public class DeadlockExample {
    private final Object lock1 = new Object();
    private final Object lock2 = new Object();
    
    // Potential deadlock scenario
    public void method1() {
        synchronized (lock1) {
            System.out.println("Thread " + Thread.currentThread().getName() + " acquired lock1");
            
            try { Thread.sleep(100); } catch (InterruptedException e) {}
            
            synchronized (lock2) {
                System.out.println("Thread " + Thread.currentThread().getName() + " acquired lock2");
            }
        }
    }
    
    public void method2() {
        synchronized (lock2) {
            System.out.println("Thread " + Thread.currentThread().getName() + " acquired lock2");
            
            try { Thread.sleep(100); } catch (InterruptedException e) {}
            
            synchronized (lock1) {
                System.out.println("Thread " + Thread.currentThread().getName() + " acquired lock1");
            }
        }
    }
    
    // Deadlock prevention: consistent lock ordering
    public void safeMethod1() {
        synchronized (lock1) {
            synchronized (lock2) {
                // Always acquire locks in same order
            }
        }
    }
    
    public void safeMethod2() {
        synchronized (lock1) { // Same order as safeMethod1
            synchronized (lock2) {
                // No deadlock possible
            }
        }
    }
}
```

## wait(), notify(), and notifyAll()

These methods enable thread communication and coordination.

### Basic wait/notify Pattern

```java
public class WaitNotifyExample {
    private boolean condition = false;
    private final Object lock = new Object();
    
    public void waitingMethod() throws InterruptedException {
        synchronized (lock) {
            while (!condition) {
                System.out.println("Waiting for condition...");
                lock.wait(); // Release lock and wait
            }
            System.out.println("Condition met, proceeding...");
        }
    }
    
    public void notifyingMethod() {
        synchronized (lock) {
            condition = true;
            System.out.println("Condition set, notifying...");
            lock.notify(); // Wake up one waiting thread
        }
    }
}
```

### Producer-Consumer Pattern

```java
import java.util.LinkedList;
import java.util.Queue;

public class ProducerConsumerExample {
    private final Queue<Integer> queue = new LinkedList<>();
    private final int capacity = 5;
    private final Object lock = new Object();
    
    public void produce(int item) throws InterruptedException {
        synchronized (lock) {
            while (queue.size() == capacity) {
                System.out.println("Queue full, producer waiting...");
                lock.wait(); // Wait until space available
            }
            
            queue.offer(item);
            System.out.println("Produced: " + item + " (Queue size: " + queue.size() + ")");
            lock.notifyAll(); // Notify all waiting consumers
        }
    }
    
    public int consume() throws InterruptedException {
        synchronized (lock) {
            while (queue.isEmpty()) {
                System.out.println("Queue empty, consumer waiting...");
                lock.wait(); // Wait until items available
            }
            
            int item = queue.poll();
            System.out.println("Consumed: " + item + " (Queue size: " + queue.size() + ")");
            lock.notifyAll(); // Notify all waiting producers
            
            return item;
        }
    }
    
    // Producer thread
    static class Producer implements Runnable {
        private final ProducerConsumerExample pc;
        
        public Producer(ProducerConsumerExample pc) {
            this.pc = pc;
        }
        
        @Override
        public void run() {
            try {
                for (int i = 1; i <= 10; i++) {
                    pc.produce(i);
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
    
    // Consumer thread
    static class Consumer implements Runnable {
        private final ProducerConsumerExample pc;
        
        public Consumer(ProducerConsumerExample pc) {
            this.pc = pc;
        }
        
        @Override
        public void run() {
            try {
                for (int i = 1; i <= 10; i++) {
                    pc.consume();
                    Thread.sleep(150);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
```

### wait/notify Best Practices

```java
public class WaitNotifyBestPractices {
    private boolean condition = false;
    private final Object lock = new Object();
    
    public void correctWaitPattern() throws InterruptedException {
        synchronized (lock) {
            // Always use while loop, not if
            while (!condition) {
                lock.wait(); // Can have spurious wakeups
            }
            // Process when condition is true
        }
    }
    
    public void correctNotifyPattern() {
        synchronized (lock) {
            // Change the condition
            condition = true;
            
            // Use notifyAll() unless you're sure only one thread should wake up
            lock.notifyAll(); // Safer than notify()
        }
    }
    
    // Incorrect patterns to avoid
    public void incorrectWaitPattern() throws InterruptedException {
        synchronized (lock) {
            if (!condition) { // Wrong: use while, not if
                lock.wait();
            }
        }
    }
    
    public void incorrectNotifyPattern() {
        // Wrong: notify without holding the lock
        lock.notify(); // IllegalMonitorStateException
    }
}
```

## Lock Interface and ReentrantLock

The `Lock` interface provides more flexible locking than `synchronized`.

### Basic ReentrantLock Usage

```java
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class ReentrantLockExample {
    private int counter = 0;
    private final Lock lock = new ReentrantLock();
    
    public void increment() {
        lock.lock(); // Acquire lock
        try {
            counter++; // Critical section
        } finally {
            lock.unlock(); // Always release in finally block
        }
    }
    
    // Trylock with timeout
    public boolean tryIncrement() {
        if (lock.tryLock()) { // Non-blocking attempt
            try {
                counter++;
                return true;
            } finally {
                lock.unlock();
            }
        }
        return false; // Could not acquire lock
    }
    
    // Trylock with timeout
    public boolean tryIncrementWithTimeout() throws InterruptedException {
        if (lock.tryLock(1, TimeUnit.SECONDS)) {
            try {
                counter++;
                return true;
            } finally {
                lock.unlock();
            }
        }
        return false; // Timeout occurred
    }
    
    // Interruptible lock
    public void interruptibleIncrement() throws InterruptedException {
        lock.lockInterruptibly(); // Can be interrupted while waiting
        try {
            counter++;
        } finally {
            lock.unlock();
        }
    }
}
```

### Lock vs synchronized Comparison

```java
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class LockVsSynchronized {
    private int counter = 0;
    private final Lock lock = new ReentrantLock();
    
    // Using synchronized
    public synchronized void synchronizedIncrement() {
        counter++;
    }
    
    // Using Lock
    public void lockIncrement() {
        lock.lock();
        try {
            counter++;
        } finally {
            lock.unlock();
        }
    }
    
    // Lock advantages: tryLock, timeout, interruptible
    public boolean tryIncrementNonBlocking() {
        if (lock.tryLock()) {
            try {
                counter++;
                return true;
            } finally {
                lock.unlock();
            }
        }
        return false; // synchronized cannot do this
    }
}
```

### Condition Variables

```java
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class ConditionExample {
    private final Lock lock = new ReentrantLock();
    private final Condition notEmpty = lock.newCondition();
    private final Condition notFull = lock.newCondition();
    
    private final Object[] items = new Object[10];
    private int count = 0;
    private int putIndex = 0;
    private int takeIndex = 0;
    
    public void put(Object item) throws InterruptedException {
        lock.lock();
        try {
            while (count == items.length) {
                notFull.await(); // Wait until not full
            }
            
            items[putIndex] = item;
            putIndex = (putIndex + 1) % items.length;
            count++;
            
            notEmpty.signal(); // Signal that item is available
        } finally {
            lock.unlock();
        }
    }
    
    public Object take() throws InterruptedException {
        lock.lock();
        try {
            while (count == 0) {
                notEmpty.await(); // Wait until not empty
            }
            
            Object item = items[takeIndex];
            items[takeIndex] = null;
            takeIndex = (takeIndex + 1) % items.length;
            count--;
            
            notFull.signal(); // Signal that space is available
            return item;
        } finally {
            lock.unlock();
        }
    }
}
```

## ReadWriteLock

ReadWriteLock allows multiple readers or one writer, improving performance for read-heavy scenarios.

```java
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ReadWriteLockExample {
    private final ReadWriteLock rwLock = new ReentrantReadWriteLock();
    private final Lock readLock = rwLock.readLock();
    private final Lock writeLock = rwLock.writeLock();
    
    private String data = "initial data";
    
    // Multiple threads can read simultaneously
    public String readData() {
        readLock.lock();
        try {
            // Simulate read operation
            Thread.sleep(100);
            return data;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } finally {
            readLock.unlock();
        }
    }
    
    // Only one thread can write at a time
    public void writeData(String newData) {
        writeLock.lock();
        try {
            // Simulate write operation
            Thread.sleep(200);
            this.data = newData;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            writeLock.unlock();
        }
    }
    
    // Demonstration
    public static void main(String[] args) {
        ReadWriteLockExample example = new ReadWriteLockExample();
        
        // Multiple reader threads
        for (int i = 0; i < 5; i++) {
            new Thread(() -> {
                String data = example.readData();
                System.out.println("Read: " + data + " by " + Thread.currentThread().getName());
            }, "Reader-" + i).start();
        }
        
        // Single writer thread
        new Thread(() -> {
            example.writeData("updated data");
            System.out.println("Data updated by " + Thread.currentThread().getName());
        }, "Writer").start();
    }
}
```

## Semaphore

Semaphore controls access to a resource with a limited number of permits.

```java
import java.util.concurrent.Semaphore;

public class SemaphoreExample {
    private final Semaphore semaphore = new Semaphore(3); // 3 permits
    
    public void accessResource() {
        try {
            semaphore.acquire(); // Acquire permit
            System.out.println(Thread.currentThread().getName() + " acquired permit");
            
            // Simulate resource usage
            Thread.sleep(2000);
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            System.out.println(Thread.currentThread().getName() + " released permit");
            semaphore.release(); // Release permit
        }
    }
    
    // Try to acquire without blocking
    public boolean tryAccessResource() {
        if (semaphore.tryAcquire()) {
            try {
                System.out.println(Thread.currentThread().getName() + " acquired permit (non-blocking)");
                Thread.sleep(1000);
                return true;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            } finally {
                semaphore.release();
            }
        } else {
            System.out.println(Thread.currentThread().getName() + " could not acquire permit");
            return false;
        }
    }
    
    public static void main(String[] args) {
        SemaphoreExample example = new SemaphoreExample();
        
        // Create 10 threads, but only 3 can access resource simultaneously
        for (int i = 0; i < 10; i++) {
            new Thread(example::accessResource, "Thread-" + i).start();
        }
    }
}
```

## CountDownLatch

CountDownLatch allows threads to wait until a set of operations completes.

```java
import java.util.concurrent.CountDownLatch;

public class CountDownLatchExample {
    
    public static void main(String[] args) throws InterruptedException {
        int numberOfWorkers = 5;
        CountDownLatch latch = new CountDownLatch(numberOfWorkers);
        
        // Start worker threads
        for (int i = 0; i < numberOfWorkers; i++) {
            new Thread(new Worker(latch), "Worker-" + i).start();
        }
        
        System.out.println("Main thread waiting for workers to complete...");
        latch.await(); // Wait until count reaches 0
        System.out.println("All workers completed. Main thread proceeding.");
    }
    
    static class Worker implements Runnable {
        private final CountDownLatch latch;
        
        public Worker(CountDownLatch latch) {
            this.latch = latch;
        }
        
        @Override
        public void run() {
            try {
                // Simulate work
                Thread.sleep((long) (Math.random() * 3000));
                System.out.println(Thread.currentThread().getName() + " completed work");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown(); // Decrement count
            }
        }
    }
}
```

## CyclicBarrier

CyclicBarrier allows threads to wait for each other at a synchronization point.

```java
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;

public class CyclicBarrierExample {
    
    public static void main(String[] args) {
        int numberOfThreads = 4;
        
        // Barrier action runs when all threads reach the barrier
        Runnable barrierAction = () -> {
            System.out.println("All threads reached barrier. Proceeding to next phase...");
        };
        
        CyclicBarrier barrier = new CyclicBarrier(numberOfThreads, barrierAction);
        
        for (int i = 0; i < numberOfThreads; i++) {
            new Thread(new Task(barrier), "Thread-" + i).start();
        }
    }
    
    static class Task implements Runnable {
        private final CyclicBarrier barrier;
        
        public Task(CyclicBarrier barrier) {
            this.barrier = barrier;
        }
        
        @Override
        public void run() {
            try {
                // Phase 1
                System.out.println(Thread.currentThread().getName() + " working on phase 1");
                Thread.sleep((long) (Math.random() * 2000));
                System.out.println(Thread.currentThread().getName() + " completed phase 1");
                
                barrier.await(); // Wait for all threads
                
                // Phase 2
                System.out.println(Thread.currentThread().getName() + " working on phase 2");
                Thread.sleep((long) (Math.random() * 2000));
                System.out.println(Thread.currentThread().getName() + " completed phase 2");
                
            } catch (InterruptedException | BrokenBarrierException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
```

## Exchanger

Exchanger allows two threads to exchange objects at a synchronization point.

```java
import java.util.concurrent.Exchanger;

public class ExchangerExample {
    
    public static void main(String[] args) {
        Exchanger<String> exchanger = new Exchanger<>();
        
        new Thread(new Producer(exchanger), "Producer").start();
        new Thread(new Consumer(exchanger), "Consumer").start();
    }
    
    static class Producer implements Runnable {
        private final Exchanger<String> exchanger;
        
        public Producer(Exchanger<String> exchanger) {
            this.exchanger = exchanger;
        }
        
        @Override
        public void run() {
            try {
                for (int i = 1; i <= 5; i++) {
                    String data = "Data-" + i;
                    System.out.println("Producer created: " + data);
                    
                    // Exchange data with consumer
                    String received = exchanger.exchange(data);
                    System.out.println("Producer received: " + received);
                    
                    Thread.sleep(1000);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
    
    static class Consumer implements Runnable {
        private final Exchanger<String> exchanger;
        
        public Consumer(Exchanger<String> exchanger) {
            this.exchanger = exchanger;
        }
        
        @Override
        public void run() {
            try {
                for (int i = 1; i <= 5; i++) {
                    String ack = "ACK-" + i;
                    
                    // Exchange acknowledgment with producer
                    String received = exchanger.exchange(ack);
                    System.out.println("Consumer received: " + received);
                    System.out.println("Consumer sent: " + ack);
                    
                    Thread.sleep(1500);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
```

## Summary

Synchronization mechanisms are essential for thread safety:

- **synchronized**: Simple, built-in mutual exclusion
- **Lock/ReentrantLock**: More flexible than synchronized
- **ReadWriteLock**: Optimized for read-heavy scenarios
- **Semaphore**: Controls access to limited resources
- **CountDownLatch**: One-time coordination mechanism
- **CyclicBarrier**: Reusable synchronization point
- **Exchanger**: Two-thread data exchange

Choose the appropriate mechanism based on your specific use case and performance requirements.

Next: [Advanced Threading Concepts](04-Advanced-Threading-Concepts.md)