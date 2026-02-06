# BlockingQueue - Complete Guide (Basic to Advanced)

## Table of Contents
1. [Introduction](#introduction)
2. [What is BlockingQueue?](#what-is-blockingqueue)
3. [Why Use BlockingQueue?](#why-use-blockingqueue)
4. [BlockingQueue Operations](#blockingqueue-operations)
5. [Types of BlockingQueue](#types-of-blockingqueue)
6. [Basic Examples](#basic-examples)
7. [Advanced Concepts](#advanced-concepts)
8. [Real-World Applications](#real-world-applications)
9. [Best Practices](#best-practices)
10. [Common Pitfalls](#common-pitfalls)

---

## Introduction

BlockingQueue ek special type ka Queue hai jo **thread-safe** hai aur **automatic blocking** provide karta hai.

### Key Features:
✅ Thread-safe operations
✅ Automatic blocking when empty/full
✅ No need for explicit synchronization
✅ Built-in wait/notify mechanism
✅ Producer-Consumer pattern ke liye perfect

---

## What is BlockingQueue?

BlockingQueue ek interface hai `java.util.concurrent` package mein.

```java
public interface BlockingQueue<E> extends Queue<E> {
    // Blocking operations
    void put(E e) throws InterruptedException;
    E take() throws InterruptedException;
    
    // Non-blocking operations
    boolean offer(E e);
    E poll();
    
    // Timed operations
    boolean offer(E e, long timeout, TimeUnit unit);
    E poll(long timeout, TimeUnit unit);
}
```

### Hierarchy:
```
Collection
    ↓
  Queue
    ↓
BlockingQueue
    ↓
├── ArrayBlockingQueue
├── LinkedBlockingQueue
├── PriorityBlockingQueue
├── DelayQueue
├── SynchronousQueue
└── LinkedTransferQueue
```

---

## Why Use BlockingQueue?

### Without BlockingQueue (Manual Synchronization):
```java
class ManualQueue {
    private Queue<String> queue = new LinkedList<>();
    private int capacity = 5;
    
    public synchronized void put(String item) throws InterruptedException {
        while (queue.size() == capacity) {
            wait(); // Queue full, wait karo
        }
        queue.add(item);
        notifyAll(); // Consumers ko jaga do
    }
    
    public synchronized String take() throws InterruptedException {
        while (queue.isEmpty()) {
            wait(); // Queue empty, wait karo
        }
        String item = queue.remove();
        notifyAll(); // Producers ko jaga do
        return item;
    }
}
```

### With BlockingQueue (Automatic):
```java
BlockingQueue<String> queue = new ArrayBlockingQueue<>(5);

// Producer
queue.put(item); // Automatically blocks if full

// Consumer
String item = queue.take(); // Automatically blocks if empty
```

**Benefits:**
- ✅ Less code
- ✅ No manual synchronization
- ✅ No wait/notify needed
- ✅ Thread-safe by default
- ✅ Cleaner and safer

---

## BlockingQueue Operations

### 1. Blocking Operations

#### put(E e) - Add element (blocks if full)
```java
BlockingQueue<String> queue = new ArrayBlockingQueue<>(5);

queue.put("Item 1"); // Adds immediately
queue.put("Item 2"); // Adds immediately
// ... fill queue ...
queue.put("Item 6"); // BLOCKS until space available
```

#### take() - Remove element (blocks if empty)
```java
String item = queue.take(); // Gets immediately if available
String item2 = queue.take(); // BLOCKS if queue is empty
```

### 2. Non-Blocking Operations

#### offer(E e) - Add element (returns false if full)
```java
boolean added = queue.offer("Item"); // true if added, false if full
```

#### poll() - Remove element (returns null if empty)
```java
String item = queue.poll(); // Returns item or null if empty
```

### 3. Timed Operations

#### offer(E e, timeout, unit) - Add with timeout
```java
boolean added = queue.offer("Item", 5, TimeUnit.SECONDS);
// Waits max 5 seconds, returns false if still full
```

#### poll(timeout, unit) - Remove with timeout
```java
String item = queue.poll(5, TimeUnit.SECONDS);
// Waits max 5 seconds, returns null if still empty
```

### 4. Inspection Operations

```java
int size = queue.size();              // Current size
int remaining = queue.remainingCapacity(); // Space left
boolean empty = queue.isEmpty();      // Is empty?
E element = queue.peek();             // View without removing
```

### Operation Comparison Table

| Operation | Throws Exception | Returns Special | Blocks | Times Out |
|-----------|-----------------|-----------------|--------|-----------|
| Insert    | add(e)          | offer(e)        | put(e) | offer(e, time, unit) |
| Remove    | remove()        | poll()          | take() | poll(time, unit) |
| Examine   | element()       | peek()          | N/A    | N/A |

---

## Types of BlockingQueue

### 1. ArrayBlockingQueue

**Fixed-size bounded queue backed by array**

```java
BlockingQueue<String> queue = new ArrayBlockingQueue<>(10);
```

**Characteristics:**
- ✅ Fixed capacity (must specify at creation)
- ✅ FIFO ordering
- ✅ Fairness option available
- ✅ Good performance
- ❌ Cannot grow dynamically

**Example:**
```java
// With fairness
BlockingQueue<String> fairQueue = new ArrayBlockingQueue<>(10, true);

// Producer
queue.put("Item 1");
queue.put("Item 2");

// Consumer
String item = queue.take();
```

**Use Case:** Fixed-size buffer, thread pool task queues

### 2. LinkedBlockingQueue

**Optionally bounded queue backed by linked nodes**

```java
// Unbounded
BlockingQueue<String> unbounded = new LinkedBlockingQueue<>();

// Bounded
BlockingQueue<String> bounded = new LinkedBlockingQueue<>(100);
```

**Characteristics:**
- ✅ Can be bounded or unbounded
- ✅ FIFO ordering
- ✅ Higher throughput than ArrayBlockingQueue
- ✅ Separate locks for put/take (better concurrency)
- ⚠️ Unbounded can cause memory issues

**Example:**
```java
BlockingQueue<Task> taskQueue = new LinkedBlockingQueue<>(1000);

// Producer thread
taskQueue.put(new Task("Process data"));

// Consumer thread
Task task = taskQueue.take();
task.execute();
```

**Use Case:** Work queues, message passing, unbounded scenarios

### 3. PriorityBlockingQueue

**Unbounded queue with priority ordering**

```java
BlockingQueue<Task> priorityQueue = new PriorityBlockingQueue<>();
```

**Characteristics:**
- ✅ Elements ordered by priority (natural ordering or Comparator)
- ✅ Unbounded (grows as needed)
- ✅ Thread-safe
- ❌ No capacity restrictions
- ❌ take() blocks only when empty

**Example:**
```java
class Task implements Comparable<Task> {
    String name;
    int priority;
    
    @Override
    public int compareTo(Task other) {
        return Integer.compare(other.priority, this.priority); // Higher first
    }
}

PriorityBlockingQueue<Task> queue = new PriorityBlockingQueue<>();
queue.put(new Task("Low", 1));
queue.put(new Task("High", 10));
queue.put(new Task("Medium", 5));

Task task = queue.take(); // Gets "High" priority task first
```

**Use Case:** Task scheduling, priority-based processing

### 4. DelayQueue

**Queue where elements become available after delay**

```java
BlockingQueue<DelayedTask> delayQueue = new DelayQueue<>();
```

**Characteristics:**
- ✅ Elements available only after their delay expires
- ✅ Unbounded
- ✅ Elements must implement Delayed interface
- ✅ Useful for scheduling

**Example:**
```java
class DelayedTask implements Delayed {
    private String name;
    private long startTime;
    
    public DelayedTask(String name, long delayInMillis) {
        this.name = name;
        this.startTime = System.currentTimeMillis() + delayInMillis;
    }
    
    @Override
    public long getDelay(TimeUnit unit) {
        long remaining = startTime - System.currentTimeMillis();
        return unit.convert(remaining, TimeUnit.MILLISECONDS);
    }
    
    @Override
    public int compareTo(Delayed other) {
        return Long.compare(this.startTime, ((DelayedTask)other).startTime);
    }
}

DelayQueue<DelayedTask> queue = new DelayQueue<>();
queue.put(new DelayedTask("Task 1", 5000)); // Available after 5 seconds
queue.put(new DelayedTask("Task 2", 2000)); // Available after 2 seconds

DelayedTask task = queue.take(); // Blocks until first task is ready
```

**Use Case:** Scheduled tasks, cache expiration, timed events

### 5. SynchronousQueue

**Queue with no storage capacity**

```java
BlockingQueue<String> syncQueue = new SynchronousQueue<>();
```

**Characteristics:**
- ✅ Zero capacity (no storage)
- ✅ Direct handoff between threads
- ✅ put() blocks until take() is called
- ✅ take() blocks until put() is called
- ✅ Very fast for direct transfers

**Example:**
```java
SynchronousQueue<String> queue = new SynchronousQueue<>();

// Producer thread
new Thread(() -> {
    try {
        System.out.println("Putting item...");
        queue.put("Item"); // Blocks until consumer takes it
        System.out.println("Item handed off");
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}).start();

// Consumer thread
new Thread(() -> {
    try {
        Thread.sleep(2000); // Wait 2 seconds
        System.out.println("Taking item...");
        String item = queue.take(); // Producer unblocks
        System.out.println("Got: " + item);
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}).start();
```

**Use Case:** Direct thread-to-thread handoffs, cached thread pools

### 6. LinkedTransferQueue

**Unbounded queue with transfer capability**

```java
TransferQueue<String> transferQueue = new LinkedTransferQueue<>();
```

**Characteristics:**
- ✅ Unbounded
- ✅ FIFO ordering
- ✅ transfer() method for direct handoff
- ✅ Combines features of other queues
- ✅ High performance

**Example:**
```java
LinkedTransferQueue<String> queue = new LinkedTransferQueue<>();

// Producer with transfer (waits for consumer)
new Thread(() -> {
    try {
        queue.transfer("Item"); // Blocks until consumed
        System.out.println("Item transferred");
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}).start();

// Consumer
new Thread(() -> {
    try {
        Thread.sleep(1000);
        String item = queue.take();
        System.out.println("Received: " + item);
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}).start();
```

**Use Case:** Message passing, high-performance scenarios

---

## Basic Examples

### Example 1: Simple Producer-Consumer

```java
import java.util.concurrent.*;

public class SimpleProducerConsumer {
    public static void main(String[] args) {
        BlockingQueue<Integer> queue = new ArrayBlockingQueue<>(5);
        
        // Producer
        new Thread(() -> {
            try {
                for (int i = 1; i <= 10; i++) {
                    System.out.println("Producing: " + i);
                    queue.put(i);
                    Thread.sleep(500);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Producer").start();
        
        // Consumer
        new Thread(() -> {
            try {
                for (int i = 1; i <= 10; i++) {
                    Integer item = queue.take();
                    System.out.println("Consuming: " + item);
                    Thread.sleep(1000);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Consumer").start();
    }
}
```

### Example 2: Multiple Producers and Consumers

```java
public class MultipleProducersConsumers {
    public static void main(String[] args) {
        BlockingQueue<String> queue = new LinkedBlockingQueue<>(10);
        
        // 3 Producers
        for (int i = 1; i <= 3; i++) {
            final int producerId = i;
            new Thread(() -> {
                try {
                    for (int j = 1; j <= 5; j++) {
                        String item = "P" + producerId + "-Item" + j;
                        queue.put(item);
                        System.out.println("Producer " + producerId + " produced: " + item);
                        Thread.sleep(300);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "Producer-" + i).start();
        }
        
        // 2 Consumers
        for (int i = 1; i <= 2; i++) {
            final int consumerId = i;
            new Thread(() -> {
                try {
                    while (true) {
                        String item = queue.take();
                        System.out.println("Consumer " + consumerId + " consumed: " + item);
                        Thread.sleep(500);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "Consumer-" + i).start();
        }
    }
}
```

### Example 3: Using offer() and poll() (Non-blocking)

```java
public class NonBlockingExample {
    public static void main(String[] args) {
        BlockingQueue<String> queue = new ArrayBlockingQueue<>(3);
        
        // Try to add items
        System.out.println("Adding Item1: " + queue.offer("Item1")); // true
        System.out.println("Adding Item2: " + queue.offer("Item2")); // true
        System.out.println("Adding Item3: " + queue.offer("Item3")); // true
        System.out.println("Adding Item4: " + queue.offer("Item4")); // false (full)
        
        // Try to remove items
        System.out.println("Removing: " + queue.poll()); // Item1
        System.out.println("Removing: " + queue.poll()); // Item2
        System.out.println("Removing: " + queue.poll()); // Item3
        System.out.println("Removing: " + queue.poll()); // null (empty)
    }
}
```

---

## Advanced Concepts

### 1. Timed Operations

```java
public class TimedOperationsExample {
    public static void main(String[] args) throws InterruptedException {
        BlockingQueue<String> queue = new ArrayBlockingQueue<>(2);
        
        // Fill the queue
        queue.put("Item1");
        queue.put("Item2");
        
        // Try to add with timeout
        boolean added = queue.offer("Item3", 2, TimeUnit.SECONDS);
        System.out.println("Added with timeout: " + added); // false after 2 seconds
        
        // Remove one item
        queue.take();
        
        // Try again
        added = queue.offer("Item3", 2, TimeUnit.SECONDS);
        System.out.println("Added with timeout: " + added); // true
        
        // Try to remove with timeout from empty queue
        queue.clear();
        String item = queue.poll(2, TimeUnit.SECONDS);
        System.out.println("Removed with timeout: " + item); // null after 2 seconds
    }
}
```

### 2. Draining Queue

```java
public class DrainingExample {
    public static void main(String[] args) throws InterruptedException {
        BlockingQueue<String> queue = new LinkedBlockingQueue<>();
        
        // Add items
        queue.put("Item1");
        queue.put("Item2");
        queue.put("Item3");
        queue.put("Item4");
        queue.put("Item5");
        
        // Drain to collection
        List<String> drained = new ArrayList<>();
        int count = queue.drainTo(drained);
        
        System.out.println("Drained " + count + " items");
        System.out.println("Items: " + drained);
        System.out.println("Queue size: " + queue.size()); // 0
        
        // Drain with limit
        queue.put("A");
        queue.put("B");
        queue.put("C");
        
        List<String> limited = new ArrayList<>();
        queue.drainTo(limited, 2); // Drain only 2 items
        
        System.out.println("Limited drain: " + limited); // [A, B]
        System.out.println("Remaining: " + queue.size()); // 1
    }
}
```

### 3. Custom Blocking Behavior

```java
public class CustomBlockingBehavior {
    private BlockingQueue<Task> queue = new LinkedBlockingQueue<>();
    private volatile boolean shutdown = false;
    
    public void submitTask(Task task) throws InterruptedException {
        if (shutdown) {
            throw new IllegalStateException("Queue is shutdown");
        }
        queue.put(task);
    }
    
    public Task getTask() throws InterruptedException {
        while (!shutdown) {
            Task task = queue.poll(1, TimeUnit.SECONDS);
            if (task != null) {
                return task;
            }
            // Check shutdown flag periodically
        }
        return null; // Shutdown
    }
    
    public void shutdown() {
        shutdown = true;
    }
}
```

---

## Real-World Applications

### 1. Thread Pool Implementation

```java
public class SimpleThreadPool {
    private final BlockingQueue<Runnable> taskQueue;
    private final List<WorkerThread> workers;
    private volatile boolean shutdown = false;
    
    public SimpleThreadPool(int numThreads, int queueCapacity) {
        taskQueue = new ArrayBlockingQueue<>(queueCapacity);
        workers = new ArrayList<>();
        
        for (int i = 0; i < numThreads; i++) {
            WorkerThread worker = new WorkerThread();
            workers.add(worker);
            worker.start();
        }
    }
    
    public void submit(Runnable task) throws InterruptedException {
        if (shutdown) {
            throw new IllegalStateException("ThreadPool is shutdown");
        }
        taskQueue.put(task);
    }
    
    public void shutdown() {
        shutdown = true;
        for (WorkerThread worker : workers) {
            worker.interrupt();
        }
    }
    
    private class WorkerThread extends Thread {
        @Override
        public void run() {
            while (!shutdown) {
                try {
                    Runnable task = taskQueue.poll(1, TimeUnit.SECONDS);
                    if (task != null) {
                        task.run();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }
}
```

### 2. Message Queue System

```java
public class MessageQueueSystem {
    private final BlockingQueue<Message> messageQueue;
    
    public MessageQueueSystem(int capacity) {
        this.messageQueue = new LinkedBlockingQueue<>(capacity);
    }
    
    // Publisher
    public void publish(Message message) throws InterruptedException {
        messageQueue.put(message);
        System.out.println("Published: " + message);
    }
    
    // Subscriber
    public Message subscribe() throws InterruptedException {
        return messageQueue.take();
    }
    
    // Subscriber with timeout
    public Message subscribe(long timeout, TimeUnit unit) throws InterruptedException {
        return messageQueue.poll(timeout, unit);
    }
    
    static class Message {
        String topic;
        String content;
        long timestamp;
        
        public Message(String topic, String content) {
            this.topic = topic;
            this.content = content;
            this.timestamp = System.currentTimeMillis();
        }
        
        @Override
        public String toString() {
            return topic + ": " + content;
        }
    }
}
```

### 3. Log Processing System

```java
public class LogProcessor {
    private final BlockingQueue<LogEntry> logQueue;
    private final Thread processorThread;
    private volatile boolean running = true;
    
    public LogProcessor(int queueSize) {
        this.logQueue = new ArrayBlockingQueue<>(queueSize);
        this.processorThread = new Thread(this::processLogs);
        this.processorThread.start();
    }
    
    public void log(String level, String message) {
        LogEntry entry = new LogEntry(level, message);
        
        // Non-blocking - drop if queue is full
        if (!logQueue.offer(entry)) {
            System.err.println("Log queue full, dropping: " + message);
        }
    }
    
    private void processLogs() {
        while (running) {
            try {
                LogEntry entry = logQueue.poll(1, TimeUnit.SECONDS);
                if (entry != null) {
                    // Process log entry (write to file, send to server, etc.)
                    System.out.println("[" + entry.level + "] " + entry.message);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
    
    public void shutdown() {
        running = false;
        processorThread.interrupt();
    }
    
    static class LogEntry {
        String level;
        String message;
        long timestamp;
        
        LogEntry(String level, String message) {
            this.level = level;
            this.message = message;
            this.timestamp = System.currentTimeMillis();
        }
    }
}
```

---

## Best Practices

### 1. Choose Right Queue Type

```java
// Fixed-size buffer
BlockingQueue<Task> fixedBuffer = new ArrayBlockingQueue<>(100);

// Unbounded queue (be careful!)
BlockingQueue<Task> unbounded = new LinkedBlockingQueue<>();

// Priority-based processing
BlockingQueue<Task> priority = new PriorityBlockingQueue<>();

// Scheduled tasks
BlockingQueue<DelayedTask> scheduled = new DelayQueue<>();
```

### 2. Handle InterruptedException Properly

```java
// Good
try {
    queue.put(item);
} catch (InterruptedException e) {
    Thread.currentThread().interrupt(); // Restore interrupt status
    // Cleanup if needed
    return;
}

// Bad
try {
    queue.put(item);
} catch (InterruptedException e) {
    // Ignoring exception - BAD!
}
```

### 3. Use Appropriate Operation

```java
// Blocking - when you can wait
queue.put(item);
Item item = queue.take();

// Non-blocking - when you can't wait
boolean added = queue.offer(item);
Item item = queue.poll();

// Timed - when you want timeout
boolean added = queue.offer(item, 5, TimeUnit.SECONDS);
Item item = queue.poll(5, TimeUnit.SECONDS);
```

### 4. Bounded vs Unbounded

```java
// Bounded - prevents memory issues
BlockingQueue<Task> bounded = new LinkedBlockingQueue<>(1000);

// Unbounded - can cause OutOfMemoryError
BlockingQueue<Task> unbounded = new LinkedBlockingQueue<>(); // Risky!
```

### 5. Graceful Shutdown

```java
public class GracefulShutdown {
    private BlockingQueue<Task> queue = new LinkedBlockingQueue<>();
    private volatile boolean shutdown = false;
    
    public void shutdown() {
        shutdown = true;
    }
    
    public void worker() {
        while (!shutdown || !queue.isEmpty()) {
            try {
                Task task = queue.poll(1, TimeUnit.SECONDS);
                if (task != null) {
                    task.execute();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        // Process remaining tasks
        queue.forEach(Task::execute);
    }
}
```

---

## Common Pitfalls

### 1. Memory Leaks with Unbounded Queues

```java
// BAD - Can cause OutOfMemoryError
BlockingQueue<Task> queue = new LinkedBlockingQueue<>(); // Unbounded!

while (true) {
    queue.put(new Task()); // Keeps adding, never stops
}

// GOOD - Use bounded queue
BlockingQueue<Task> queue = new LinkedBlockingQueue<>(1000);
```

### 2. Ignoring InterruptedException

```java
// BAD
try {
    queue.take();
} catch (InterruptedException e) {
    // Ignoring - thread can't be stopped!
}

// GOOD
try {
    queue.take();
} catch (InterruptedException e) {
    Thread.currentThread().interrupt();
    return; // Exit gracefully
}
```

### 3. Using Wrong Operation

```java
// BAD - Can throw exception
queue.add(item); // Throws IllegalStateException if full

// GOOD - Returns false if full
boolean added = queue.offer(item);
if (!added) {
    // Handle full queue
}
```

### 4. Not Handling Null

```java
// BAD - poll() can return null
String item = queue.poll();
item.length(); // NullPointerException if queue was empty!

// GOOD - Check for null
String item = queue.poll();
if (item != null) {
    item.length();
}
```

### 5. Deadlock with Multiple Queues

```java
// BAD - Can deadlock
void transfer(BlockingQueue<String> from, BlockingQueue<String> to) {
    String item = from.take(); // Blocks here
    to.put(item); // Might block here too
}

// GOOD - Use timed operations
void transfer(BlockingQueue<String> from, BlockingQueue<String> to) {
    String item = from.poll(5, TimeUnit.SECONDS);
    if (item != null) {
        boolean added = to.offer(item, 5, TimeUnit.SECONDS);
        if (!added) {
            // Handle failure
        }
    }
}
```

---

## Summary

### Key Points:

✅ **BlockingQueue** - Thread-safe queue with automatic blocking
✅ **put()/take()** - Blocking operations
✅ **offer()/poll()** - Non-blocking operations
✅ **Multiple Types** - Choose based on requirements
✅ **Producer-Consumer** - Perfect pattern for BlockingQueue
✅ **No Manual Sync** - Built-in thread safety
✅ **Real-World Use** - Thread pools, message queues, logging

### When to Use:

- ✅ Producer-Consumer scenarios
- ✅ Thread pool task queues
- ✅ Message passing between threads
- ✅ Rate limiting / throttling
- ✅ Buffering data streams
- ✅ Event processing systems

### Comparison with wait/notify:

| Feature | wait/notify | BlockingQueue |
|---------|-------------|---------------|
| Code Complexity | High | Low |
| Thread Safety | Manual | Automatic |
| Blocking | Manual | Automatic |
| Error Prone | Yes | No |
| Recommended | Legacy code | New code |

---

**BlockingQueue makes concurrent programming much easier and safer!** 🚀