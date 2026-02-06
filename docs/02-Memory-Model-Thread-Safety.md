# Memory Model and Thread Safety

## Table of Contents
1. [Java Memory Model (JMM)](#java-memory-model-jmm)
2. [Thread Memory Areas](#thread-memory-areas)
3. [Shared vs Local Memory](#shared-vs-local-memory)
4. [Thread Safety Issues](#thread-safety-issues)
5. [Race Conditions](#race-conditions)
6. [Memory Visibility Problems](#memory-visibility-problems)
7. [Atomic Operations](#atomic-operations)

## Java Memory Model (JMM)

The Java Memory Model defines how threads interact through memory and what behaviors are allowed in concurrent execution. It specifies:

- **Visibility**: When changes made by one thread become visible to other threads
- **Ordering**: The order in which operations appear to execute
- **Atomicity**: Which operations are indivisible

### Memory Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                        JVM Memory Layout                    │
├─────────────────────────────────────────────────────────────┤
│                    Heap Memory (Shared)                    │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  • Objects and their instance variables            │   │
│  │  • Arrays                                          │   │
│  │  • Shared between all threads                      │   │
│  │  • Garbage collection occurs here                  │   │
│  │  • Requires synchronization for thread safety      │   │
│  └─────────────────────────────────────────────────────┘   │
├─────────────────────────────────────────────────────────────┤
│                 Method Area (Shared)                       │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  • Class definitions and metadata                  │   │
│  │  • Static variables                                │   │
│  │  • Runtime constant pool                           │   │
│  │  • Method bytecode                                 │   │
│  └─────────────────────────────────────────────────────┘   │
├─────────────────────────────────────────────────────────────┤
│  Thread 1 Stack  │  Thread 2 Stack  │  Thread N Stack     │
│  ┌─────────────┐  │  ┌─────────────┐  │  ┌─────────────┐   │
│  │ Local vars  │  │  │ Local vars  │  │  │ Local vars  │   │
│  │ Method args │  │  │ Method args │  │  │ Method args │   │
│  │ Return addr │  │  │ Return addr │  │  │ Return addr │   │
│  │ Partial     │  │  │ Partial     │  │  │ Partial     │   │
│  │ results     │  │  │ results     │  │  │ results     │   │
│  │ (Thread-    │  │  │ (Thread-    │  │  │ (Thread-    │   │
│  │  safe)      │  │  │  safe)      │  │  │  safe)      │   │
│  └─────────────┘  │  └─────────────┘  │  └─────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

## Thread Memory Areas

### 1. Stack Memory (Per Thread)

Each thread has its own stack containing:

```java
public class StackMemoryDemo {
    public void demonstrateStack() {
        // These variables are stored in the calling thread's stack
        int localVar = 10;           // Primitive local variable
        String localString = "Hi";   // Local reference (object in heap)
        Object localObject = new Object(); // Local reference
        
        // Each thread calling this method gets its own copy
        methodCall(localVar);
    }
    
    private void methodCall(int parameter) {
        // Parameter and local variables in this thread's stack
        int anotherLocal = parameter * 2;
        
        // Stack frame for this method call
        // Contains: parameter, anotherLocal, return address
    }
}
```

**Stack Characteristics:**
- **Thread-specific**: Each thread has its own stack
- **LIFO Structure**: Last In, First Out
- **Automatic Management**: Variables automatically cleaned up when method exits
- **Thread-safe**: No synchronization needed for local variables
- **Size Limit**: Typically 1MB per thread (configurable with -Xss)

### 2. Heap Memory (Shared)

All threads share the heap memory:

```java
public class HeapMemoryDemo {
    // Instance variables stored in heap
    private int instanceVar = 0;
    private List<String> sharedList = new ArrayList<>();
    
    // Static variables also in heap (method area)
    private static int staticVar = 0;
    
    public void modifySharedData() {
        // Multiple threads can access these simultaneously
        instanceVar++;           // Potential race condition
        sharedList.add("item");  // Potential race condition
        staticVar++;             // Potential race condition
    }
}
```

**Heap Characteristics:**
- **Shared**: All threads can access
- **Objects Storage**: All objects and arrays
- **Garbage Collection**: Automatic memory management
- **Thread-unsafe**: Requires synchronization
- **Larger Size**: Much larger than stack memory

## Shared vs Local Memory

### Local Memory Example

```java
public class LocalMemoryExample {
    public void threadSafeMethod() {
        // These are thread-safe (in stack)
        int counter = 0;
        String message = "Hello";
        List<String> localList = new ArrayList<>();
        
        // Each thread gets its own copy
        for (int i = 0; i < 10; i++) {
            counter++;              // Safe - local variable
            localList.add("item");  // Safe - local reference
        }
        
        System.out.println("Counter: " + counter); // Always 10
    }
}
```

### Shared Memory Example

```java
public class SharedMemoryExample {
    private int sharedCounter = 0;  // Shared in heap
    private List<String> sharedList = new ArrayList<>();
    
    public void threadUnsafeMethod() {
        // These operations are NOT thread-safe
        sharedCounter++;                    // Race condition possible
        sharedList.add("item");            // Race condition possible
        
        // Multiple threads can interfere with each other
    }
    
    public synchronized void threadSafeMethod() {
        // Now these operations are thread-safe
        sharedCounter++;
        sharedList.add("item");
    }
}
```

## Thread Safety Issues

### 1. Race Conditions

A race condition occurs when multiple threads access shared data simultaneously, and the outcome depends on the timing of their execution.

```java
public class RaceConditionDemo {
    private int counter = 0;
    
    // This method is NOT thread-safe
    public void increment() {
        counter++; // This is actually 3 operations:
                   // 1. Read counter value
                   // 2. Add 1 to the value
                   // 3. Write back to counter
    }
    
    public static void main(String[] args) throws InterruptedException {
        RaceConditionDemo demo = new RaceConditionDemo();
        
        // Create multiple threads that increment counter
        Thread[] threads = new Thread[10];
        for (int i = 0; i < 10; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 1000; j++) {
                    demo.increment(); // Race condition here!
                }
            });
        }
        
        // Start all threads
        for (Thread thread : threads) {
            thread.start();
        }
        
        // Wait for all threads to complete
        for (Thread thread : threads) {
            thread.join();
        }
        
        // Expected: 10,000 but actual result may vary
        System.out.println("Final counter: " + demo.counter);
    }
}
```

### 2. Data Corruption

```java
public class DataCorruptionExample {
    private StringBuilder sharedBuilder = new StringBuilder();
    
    public void appendData(String data) {
        // StringBuilder is not thread-safe
        sharedBuilder.append(data);
        sharedBuilder.append(" - ");
        sharedBuilder.append(Thread.currentThread().getName());
        sharedBuilder.append("\n");
        
        // Multiple threads can corrupt the internal state
    }
    
    // Thread-safe version
    public synchronized void safeAppendData(String data) {
        sharedBuilder.append(data);
        sharedBuilder.append(" - ");
        sharedBuilder.append(Thread.currentThread().getName());
        sharedBuilder.append("\n");
    }
}
```

## Memory Visibility Problems

### The Visibility Issue

```java
public class VisibilityProblem {
    private boolean flag = false;
    private int counter = 0;
    
    public void writer() {
        counter = 42;
        flag = true; // Signal that counter is ready
    }
    
    public void reader() {
        while (!flag) {
            // Busy wait - might never see flag change!
        }
        // Might see flag=true but counter=0 due to reordering!
        System.out.println("Counter: " + counter);
    }
}
```

### Solution with volatile

```java
public class VisibilitySolution {
    private volatile boolean flag = false;  // Ensures visibility
    private int counter = 0;
    
    public void writer() {
        counter = 42;
        flag = true; // All previous writes are visible when this is seen
    }
    
    public void reader() {
        while (!flag) {
            // Will eventually see the flag change
        }
        // Guaranteed to see counter = 42
        System.out.println("Counter: " + counter);
    }
}
```

### volatile Keyword

The `volatile` keyword ensures:
- **Visibility**: Changes are immediately visible to all threads
- **Ordering**: Prevents certain reorderings
- **No Caching**: Value is always read from main memory

```java
public class VolatileExample {
    private volatile boolean running = true;
    private volatile int sharedValue = 0;
    
    public void stopThread() {
        running = false; // Immediately visible to all threads
    }
    
    public void workerThread() {
        while (running) { // Will see the change immediately
            // Do work
            sharedValue++; // Each write is immediately visible
        }
    }
}
```

## Atomic Operations

### What are Atomic Operations?

An atomic operation is indivisible - it either completes entirely or not at all, with no intermediate state visible to other threads.

### Examples of Atomic vs Non-Atomic

```java
public class AtomicityExample {
    private int regularInt = 0;
    private volatile int volatileInt = 0;
    private AtomicInteger atomicInt = new AtomicInteger(0);
    
    // NOT atomic - can be interrupted mid-operation
    public void incrementRegular() {
        regularInt++; // Read, increment, write - 3 separate operations
    }
    
    // NOT atomic - volatile only ensures visibility
    public void incrementVolatile() {
        volatileInt++; // Still read, increment, write
    }
    
    // ATOMIC - single indivisible operation
    public void incrementAtomic() {
        atomicInt.incrementAndGet(); // Atomic operation
    }
    
    // ATOMIC with synchronization
    public synchronized void incrementSynchronized() {
        regularInt++; // Now atomic due to synchronization
    }
}
```

### Atomic Classes

Java provides atomic classes for thread-safe operations:

```java
import java.util.concurrent.atomic.*;

public class AtomicClassesDemo {
    private AtomicInteger atomicCounter = new AtomicInteger(0);
    private AtomicBoolean atomicFlag = new AtomicBoolean(false);
    private AtomicReference<String> atomicString = new AtomicReference<>("initial");
    
    public void demonstrateAtomicOperations() {
        // Atomic increment
        int newValue = atomicCounter.incrementAndGet();
        
        // Atomic compare-and-swap
        boolean success = atomicCounter.compareAndSet(1, 2);
        
        // Atomic get-and-set
        int oldValue = atomicCounter.getAndSet(10);
        
        // Atomic boolean operations
        boolean oldFlag = atomicFlag.getAndSet(true);
        
        // Atomic reference operations
        String oldString = atomicString.getAndSet("new value");
        
        // Compare and swap for references
        boolean swapped = atomicString.compareAndSet("new value", "newer value");
    }
}
```

## Thread Safety Strategies

### 1. Immutability

```java
public final class ImmutableCounter {
    private final int value;
    
    public ImmutableCounter(int value) {
        this.value = value;
    }
    
    public int getValue() {
        return value;
    }
    
    public ImmutableCounter increment() {
        return new ImmutableCounter(value + 1); // Return new instance
    }
}
```

### 2. Thread-Local Storage

```java
public class ThreadLocalExample {
    private static ThreadLocal<Integer> threadLocalCounter = 
        ThreadLocal.withInitial(() -> 0);
    
    public void increment() {
        int current = threadLocalCounter.get();
        threadLocalCounter.set(current + 1);
    }
    
    public int getValue() {
        return threadLocalCounter.get();
    }
}
```

### 3. Synchronization

```java
public class SynchronizedExample {
    private int counter = 0;
    private final Object lock = new Object();
    
    // Method-level synchronization
    public synchronized void incrementMethod() {
        counter++;
    }
    
    // Block-level synchronization
    public void incrementBlock() {
        synchronized (lock) {
            counter++;
        }
    }
    
    // Static synchronization
    public static synchronized void staticMethod() {
        // Synchronized on class object
    }
}
```

## Memory Model Guarantees

### Happens-Before Relationship

The JMM defines a "happens-before" relationship that guarantees memory visibility:

1. **Program Order**: Actions in a thread happen-before later actions in the same thread
2. **Monitor Lock**: Unlock happens-before subsequent lock of the same monitor
3. **Volatile**: Write to volatile field happens-before subsequent read
4. **Thread Start**: Thread.start() happens-before any action in the started thread
5. **Thread Join**: Actions in a thread happen-before Thread.join() returns

```java
public class HappensBeforeExample {
    private int data = 0;
    private volatile boolean ready = false;
    
    // Thread 1
    public void writer() {
        data = 42;        // 1. Write data
        ready = true;     // 2. Write volatile flag (happens-before)
    }
    
    // Thread 2
    public void reader() {
        while (!ready) {  // 3. Read volatile flag
            // Wait
        }
        // 4. Read data - guaranteed to see data = 42
        System.out.println(data);
    }
}
```

## Best Practices for Thread Safety

1. **Prefer Immutability**: Immutable objects are inherently thread-safe
2. **Use Atomic Classes**: For simple atomic operations
3. **Minimize Shared State**: Reduce the need for synchronization
4. **Use Thread-Safe Collections**: ConcurrentHashMap, BlockingQueue, etc.
5. **Proper Synchronization**: Use synchronized, locks, or atomic operations
6. **Avoid Double-Checked Locking**: Use enum singleton or initialization-on-demand
7. **Document Thread Safety**: Clearly indicate if a class is thread-safe

## Summary

Understanding the Java Memory Model and thread safety is crucial for writing correct concurrent programs. Key concepts include:

- **Memory Areas**: Stack (thread-local) vs Heap (shared)
- **Visibility**: When changes become visible across threads
- **Atomicity**: Indivisible operations
- **Race Conditions**: Timing-dependent bugs
- **Synchronization**: Ensuring thread-safe access to shared data

Next: [Synchronization Mechanisms](03-Synchronization-Mechanisms.md)