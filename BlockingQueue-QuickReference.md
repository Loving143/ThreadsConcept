# BlockingQueue Quick Reference Guide

## Quick Comparison Table

| Queue Type | Bounded? | Ordering | Use Case |
|------------|----------|----------|----------|
| ArrayBlockingQueue | Yes (Fixed) | FIFO | Fixed-size buffers |
| LinkedBlockingQueue | Optional | FIFO | Work queues, high throughput |
| PriorityBlockingQueue | No (Unbounded) | Priority | Task scheduling |
| DelayQueue | No (Unbounded) | Delay time | Scheduled tasks |
| SynchronousQueue | Yes (0 capacity) | N/A | Direct handoff |
| LinkedTransferQueue | No (Unbounded) | FIFO | High-performance messaging |

## Operation Quick Reference

### Blocking Operations (Wait if needed)
```java
queue.put(item);        // Add - blocks if full
Item item = queue.take(); // Remove - blocks if empty
```

### Non-Blocking Operations (Return immediately)
```java
boolean added = queue.offer(item);  // Returns false if full
Item item = queue.poll();           // Returns null if empty
```

### Timed Operations (Wait with timeout)
```java
boolean added = queue.offer(item, 5, TimeUnit.SECONDS);
Item item = queue.poll(5, TimeUnit.SECONDS);
```

### Inspection Operations
```java
int size = queue.size();
int space = queue.remainingCapacity();
boolean empty = queue.isEmpty();
Item peek = queue.peek(); // View without removing
```

## Common Patterns

### Pattern 1: Simple Producer-Consumer
```java
BlockingQueue<Task> queue = new LinkedBlockingQueue<>(100);

// Producer
new Thread(() -> {
    while (true) {
        Task task = createTask();
        queue.put(task);
    }
}).start();

// Consumer
new Thread(() -> {
    while (true) {
        Task task = queue.take();
        task.execute();
    }
}).start();
```

### Pattern 2: Multiple Producers, Multiple Consumers
```java
BlockingQueue<Work> queue = new ArrayBlockingQueue<>(50);

// Start 3 producers
for (int i = 0; i < 3; i++) {
    new Thread(() -> {
        while (true) {
            queue.put(produceWork());
        }
    }).start();
}

// Start 5 consumers
for (int i = 0; i < 5; i++) {
    new Thread(() -> {
        while (true) {
            Work work = queue.take();
            process(work);
        }
    }).start();
}
```

### Pattern 3: Graceful Shutdown
```java
class Worker {
    private BlockingQueue<Task> queue = new LinkedBlockingQueue<>();
    private volatile boolean shutdown = false;
    
    public void shutdown() {
        shutdown = true;
    }
    
    public void run() {
        while (!shutdown || !queue.isEmpty()) {
            Task task = queue.poll(1, TimeUnit.SECONDS);
            if (task != null) {
                task.execute();
            }
        }
    }
}
```

### Pattern 4: Priority Task Processing
```java
PriorityBlockingQueue<PriorityTask> queue = new PriorityBlockingQueue<>();

class PriorityTask implements Comparable<PriorityTask> {
    int priority;
    Runnable task;
    
    public int compareTo(PriorityTask other) {
        return Integer.compare(other.priority, this.priority);
    }
}

// High priority tasks execute first
queue.put(new PriorityTask(10, highPriorityTask));
queue.put(new PriorityTask(1, lowPriorityTask));
```

## When to Use Which Queue?

### Use ArrayBlockingQueue when:
- ✅ You know the maximum size
- ✅ You want bounded memory usage
- ✅ FIFO ordering is sufficient
- ✅ Fairness is important (optional)

### Use LinkedBlockingQueue when:
- ✅ You need higher throughput
- ✅ Size can vary (optionally bounded)
- ✅ FIFO ordering is sufficient
- ✅ Separate put/take locks benefit you

### Use PriorityBlockingQueue when:
- ✅ Tasks have different priorities
- ✅ High priority tasks should execute first
- ✅ Unbounded queue is acceptable
- ✅ Tasks implement Comparable

### Use DelayQueue when:
- ✅ Tasks should execute after a delay
- ✅ Scheduling is required
- ✅ Cache expiration needed
- ✅ Timed events

### Use SynchronousQueue when:
- ✅ Direct thread-to-thread handoff
- ✅ No buffering needed
- ✅ Immediate processing required
- ✅ Cached thread pools

### Use LinkedTransferQueue when:
- ✅ Need transfer() capability
- ✅ High performance required
- ✅ Message passing between threads
- ✅ Unbounded queue acceptable

## Common Mistakes to Avoid

### ❌ Mistake 1: Using Unbounded Queue Without Limit
```java
// BAD - Can cause OutOfMemoryError
BlockingQueue<Task> queue = new LinkedBlockingQueue<>();
while (true) {
    queue.put(new Task()); // Never stops!
}
```

### ✅ Solution: Use Bounded Queue
```java
// GOOD - Limited memory usage
BlockingQueue<Task> queue = new LinkedBlockingQueue<>(1000);
```

### ❌ Mistake 2: Ignoring InterruptedException
```java
// BAD
try {
    queue.take();
} catch (InterruptedException e) {
    // Ignoring!
}
```

### ✅ Solution: Restore Interrupt Status
```java
// GOOD
try {
    queue.take();
} catch (InterruptedException e) {
    Thread.currentThread().interrupt();
    return;
}
```

### ❌ Mistake 3: Using add() Instead of offer()
```java
// BAD - Throws exception if full
queue.add(item); // IllegalStateException!
```

### ✅ Solution: Use offer()
```java
// GOOD - Returns false if full
if (!queue.offer(item)) {
    // Handle full queue
}
```

### ❌ Mistake 4: Not Checking poll() for null
```java
// BAD
String item = queue.poll();
item.length(); // NullPointerException!
```

### ✅ Solution: Check for null
```java
// GOOD
String item = queue.poll();
if (item != null) {
    item.length();
}
```

## Performance Tips

### Tip 1: Choose Right Capacity
```java
// Too small - frequent blocking
BlockingQueue<Task> small = new ArrayBlockingQueue<>(10);

// Too large - memory waste
BlockingQueue<Task> large = new ArrayBlockingQueue<>(1000000);

// Just right - balance between blocking and memory
BlockingQueue<Task> optimal = new ArrayBlockingQueue<>(1000);
```

### Tip 2: Use LinkedBlockingQueue for High Throughput
```java
// Better throughput due to separate locks
BlockingQueue<Task> queue = new LinkedBlockingQueue<>(1000);
```

### Tip 3: Batch Operations with drainTo()
```java
List<Task> batch = new ArrayList<>();
int count = queue.drainTo(batch, 100); // Get up to 100 items
// Process batch together
```

### Tip 4: Use Appropriate Timeout
```java
// Too short - frequent timeouts
queue.poll(10, TimeUnit.MILLISECONDS);

// Too long - slow response
queue.poll(1, TimeUnit.HOURS);

// Reasonable - balance
queue.poll(5, TimeUnit.SECONDS);
```

## Code Snippets

### Snippet 1: Thread Pool Task Queue
```java
BlockingQueue<Runnable> taskQueue = new LinkedBlockingQueue<>(100);

class Worker extends Thread {
    public void run() {
        while (true) {
            try {
                Runnable task = taskQueue.take();
                task.run();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}
```

### Snippet 2: Rate Limiter
```java
class RateLimiter {
    private BlockingQueue<Long> timestamps;
    private int maxRequests;
    private long windowMs;
    
    public RateLimiter(int maxRequests, long windowMs) {
        this.timestamps = new LinkedBlockingQueue<>(maxRequests);
        this.maxRequests = maxRequests;
        this.windowMs = windowMs;
    }
    
    public boolean allowRequest() {
        long now = System.currentTimeMillis();
        
        // Remove old timestamps
        while (!timestamps.isEmpty() && 
               now - timestamps.peek() > windowMs) {
            timestamps.poll();
        }
        
        // Check if we can add new request
        return timestamps.offer(now);
    }
}
```

### Snippet 3: Event Bus
```java
class EventBus {
    private Map<String, BlockingQueue<Event>> subscribers = new ConcurrentHashMap<>();
    
    public void subscribe(String topic, BlockingQueue<Event> queue) {
        subscribers.put(topic, queue);
    }
    
    public void publish(String topic, Event event) {
        BlockingQueue<Event> queue = subscribers.get(topic);
        if (queue != null) {
            queue.offer(event); // Non-blocking
        }
    }
}
```

## Testing BlockingQueue Code

### Test 1: Verify Blocking Behavior
```java
@Test
public void testBlockingBehavior() throws InterruptedException {
    BlockingQueue<String> queue = new ArrayBlockingQueue<>(1);
    queue.put("Item1");
    
    // This should block
    CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
        try {
            queue.put("Item2"); // Blocks
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    });
    
    Thread.sleep(100);
    assertFalse(future.isDone()); // Still blocked
    
    queue.take(); // Make space
    Thread.sleep(100);
    assertTrue(future.isDone()); // Now completed
}
```

### Test 2: Verify Order
```java
@Test
public void testFIFOOrder() throws InterruptedException {
    BlockingQueue<Integer> queue = new LinkedBlockingQueue<>();
    
    queue.put(1);
    queue.put(2);
    queue.put(3);
    
    assertEquals(1, queue.take().intValue());
    assertEquals(2, queue.take().intValue());
    assertEquals(3, queue.take().intValue());
}
```

## Summary Checklist

✅ Choose appropriate BlockingQueue type
✅ Use bounded queues to prevent memory issues
✅ Handle InterruptedException properly
✅ Use correct operation (put/take vs offer/poll)
✅ Check for null when using poll()
✅ Implement graceful shutdown
✅ Consider using drainTo() for batch processing
✅ Test blocking behavior
✅ Monitor queue size in production
✅ Use timeouts when appropriate

---

**Quick Tip:** Start with LinkedBlockingQueue for most use cases, then optimize based on specific requirements!