# Concurrent Collections and Atomic Classes

## Table of Contents
1. [Thread-Safe Collections Overview](#thread-safe-collections-overview)
2. [ConcurrentHashMap](#concurrenthashmap)
3. [BlockingQueue Implementations](#blockingqueue-implementations)
4. [CopyOnWriteArrayList](#copyonwritearraylist)
5. [ConcurrentSkipListMap](#concurrentskiplistmap)
6. [Atomic Classes](#atomic-classes)
7. [Lock-Free Programming](#lock-free-programming)
8. [Performance Comparisons](#performance-comparisons)

## Thread-Safe Collections Overview

Java provides several thread-safe collections that handle concurrent access without explicit synchronization.

### Traditional vs Concurrent Collections

```java
import java.util.*;
import java.util.concurrent.*;

public class CollectionComparison {
    
    public void demonstrateTraditionalCollections() {
        // Traditional collections - NOT thread-safe
        List<String> arrayList = new ArrayList<>();
        Map<String, Integer> hashMap = new HashMap<>();
        Set<String> hashSet = new HashSet<>();
        
        // Synchronized wrappers - thread-safe but poor performance
        List<String> syncList = Collections.synchronizedList(new ArrayList<>());
        Map<String, Integer> syncMap = Collections.synchronizedMap(new HashMap<>());
        Set<String> syncSet = Collections.synchronizedSet(new HashSet<>());
        
        // Problem with synchronized collections
        synchronized (syncList) {
            // Must synchronize iteration manually
            for (String item : syncList) {
                System.out.println(item);
            }
        }
    }
    
    public void demonstrateConcurrentCollections() {
        // Concurrent collections - thread-safe with better performance
        List<String> concurrentList = new CopyOnWriteArrayList<>();
        Map<String, Integer> concurrentMap = new ConcurrentHashMap<>();
        Queue<String> concurrentQueue = new ConcurrentLinkedQueue<>();
        BlockingQueue<String> blockingQueue = new LinkedBlockingQueue<>();
        
        // No external synchronization needed
        concurrentList.add("item1");
        concurrentMap.put("key1", 1);
        concurrentQueue.offer("element1");
        
        // Safe iteration without external synchronization
        for (String item : concurrentList) {
            System.out.println(item);
        }
    }
}
```

## ConcurrentHashMap

ConcurrentHashMap provides thread-safe map operations with high concurrency.

### Basic ConcurrentHashMap Usage

```java
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class ConcurrentHashMapExample {
    
    public void basicOperations() {
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        
        // Basic operations - thread-safe
        map.put("key1", 1);
        map.put("key2", 2);
        map.putIfAbsent("key3", 3); // Atomic operation
        
        // Atomic updates
        map.compute("key1", (key, value) -> value == null ? 1 : value + 1);
        map.computeIfAbsent("key4", key -> key.length());
        map.computeIfPresent("key2", (key, value) -> value * 2);
        
        // Atomic replacement
        map.replace("key1", 2, 10); // Replace only if current value is 2
        
        // Merge operation
        map.merge("key5", 5, Integer::sum); // If key exists, sum with existing value
        
        System.out.println("Map contents: " + map);
    }
    
    public void concurrentAccess() throws InterruptedException {
        ConcurrentHashMap<String, Integer> wordCount = new ConcurrentHashMap<>();
        ExecutorService executor = Executors.newFixedThreadPool(10);
        
        String[] words = {"java", "thread", "concurrent", "map", "atomic", "safe"};
        
        // Multiple threads updating the same map
        for (int i = 0; i < 100; i++) {
            executor.submit(() -> {
                for (String word : words) {
                    // Atomic increment
                    wordCount.merge(word, 1, Integer::sum);
                }
            });
        }
        
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        
        System.out.println("Word counts: " + wordCount);
        // Each word should appear 100 times
    }
    
    public void bulkOperations() {
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        
        // Populate map
        for (int i = 0; i < 1000; i++) {
            map.put("key" + i, i);
        }
        
        // Parallel forEach
        map.forEach(100, (key, value) -> {
            if (value % 100 == 0) {
                System.out.println(key + " = " + value);
            }
        });
        
        // Parallel search
        String result = map.search(100, (key, value) -> {
            return value > 500 ? key : null;
        });
        System.out.println("First key with value > 500: " + result);
        
        // Parallel reduce
        Integer sum = map.reduce(100, (key, value) -> value,
                                 (v1, v2) -> v1 + v2);
        System.out.println("Sum of all values: " + sum);
    }
}
```

### Advanced ConcurrentHashMap Features

```java
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

public class AdvancedConcurrentHashMap {
    
    // Using ConcurrentHashMap for caching
    private final ConcurrentHashMap<String, ExpensiveObject> cache = new ConcurrentHashMap<>();
    
    public ExpensiveObject getExpensiveObject(String key) {
        return cache.computeIfAbsent(key, k -> {
            System.out.println("Computing expensive object for: " + k);
            return new ExpensiveObject(k);
        });
    }
    
    // Frequency counter using ConcurrentHashMap
    public static class FrequencyCounter {
        private final ConcurrentHashMap<String, LongAdder> frequencies = new ConcurrentHashMap<>();
        
        public void increment(String key) {
            frequencies.computeIfAbsent(key, k -> new LongAdder()).increment();
        }
        
        public long getCount(String key) {
            LongAdder adder = frequencies.get(key);
            return adder == null ? 0 : adder.sum();
        }
        
        public void printFrequencies() {
            frequencies.forEach((key, adder) -> {
                System.out.println(key + ": " + adder.sum());
            });
        }
    }
    
    // Custom concurrent cache with size limit
    public static class ConcurrentCache<K, V> {
        private final ConcurrentHashMap<K, V> cache;
        private final int maxSize;
        
        public ConcurrentCache(int maxSize) {
            this.maxSize = maxSize;
            this.cache = new ConcurrentHashMap<>(maxSize);
        }
        
        public V get(K key) {
            return cache.get(key);
        }
        
        public V put(K key, V value) {
            if (cache.size() >= maxSize) {
                // Simple eviction: remove first entry
                K firstKey = cache.keys().nextElement();
                cache.remove(firstKey);
            }
            return cache.put(key, value);
        }
        
        public V computeIfAbsent(K key, java.util.function.Function<K, V> mappingFunction) {
            return cache.computeIfAbsent(key, k -> {
                if (cache.size() >= maxSize) {
                    K firstKey = cache.keys().nextElement();
                    cache.remove(firstKey);
                }
                return mappingFunction.apply(k);
            });
        }
    }
    
    static class ExpensiveObject {
        private final String data;
        
        public ExpensiveObject(String key) {
            // Simulate expensive computation
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            this.data = "Processed: " + key;
        }
        
        @Override
        public String toString() {
            return data;
        }
    }
}
```

## BlockingQueue Implementations

BlockingQueue provides thread-safe producer-consumer operations with blocking behavior.

### Different BlockingQueue Types

```java
import java.util.concurrent.*;

public class BlockingQueueExamples {
    
    public void demonstrateBlockingQueues() throws InterruptedException {
        // ArrayBlockingQueue - bounded queue with array storage
        BlockingQueue<String> arrayQueue = new ArrayBlockingQueue<>(10);
        
        // LinkedBlockingQueue - optionally bounded queue with linked nodes
        BlockingQueue<String> linkedQueue = new LinkedBlockingQueue<>(20);
        
        // PriorityBlockingQueue - unbounded priority queue
        BlockingQueue<Integer> priorityQueue = new PriorityBlockingQueue<>();
        
        // SynchronousQueue - no storage, direct handoff
        BlockingQueue<String> synchronousQueue = new SynchronousQueue<>();
        
        // DelayQueue - elements available only after delay
        BlockingQueue<DelayedTask> delayQueue = new DelayQueue<>();
        
        // Basic operations
        arrayQueue.put("item1"); // Blocks if queue is full
        arrayQueue.offer("item2"); // Returns false if queue is full
        arrayQueue.offer("item3", 1, TimeUnit.SECONDS); // Waits up to 1 second
        
        String item = arrayQueue.take(); // Blocks if queue is empty
        String item2 = arrayQueue.poll(); // Returns null if queue is empty
        String item3 = arrayQueue.poll(1, TimeUnit.SECONDS); // Waits up to 1 second
        
        System.out.println("Retrieved: " + item + ", " + item2 + ", " + item3);
    }
    
    // Producer-Consumer with BlockingQueue
    public void producerConsumerExample() throws InterruptedException {
        BlockingQueue<Integer> queue = new LinkedBlockingQueue<>(5);
        
        // Producer thread
        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 10; i++) {
                    queue.put(i);
                    System.out.println("Produced: " + i);
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Producer");
        
        // Consumer thread
        Thread consumer = new Thread(() -> {
            try {
                while (true) {
                    Integer item = queue.take();
                    System.out.println("Consumed: " + item);
                    Thread.sleep(200);
                    
                    if (item == 10) break; // Stop after consuming last item
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Consumer");
        
        producer.start();
        consumer.start();
        
        producer.join();
        consumer.join();
    }
    
    // Work distribution using BlockingQueue
    public void workDistributionExample() throws InterruptedException {
        BlockingQueue<Task> taskQueue = new LinkedBlockingQueue<>();
        int numWorkers = 3;
        
        // Create worker threads
        Thread[] workers = new Thread[numWorkers];
        for (int i = 0; i < numWorkers; i++) {
            workers[i] = new Thread(new Worker(taskQueue), "Worker-" + i);
            workers[i].start();
        }
        
        // Add tasks to queue
        for (int i = 1; i <= 20; i++) {
            taskQueue.put(new Task("Task-" + i));
        }
        
        // Add poison pills to stop workers
        for (int i = 0; i < numWorkers; i++) {
            taskQueue.put(Task.POISON_PILL);
        }
        
        // Wait for workers to complete
        for (Thread worker : workers) {
            worker.join();
        }
    }
    
    static class Worker implements Runnable {
        private final BlockingQueue<Task> queue;
        
        public Worker(BlockingQueue<Task> queue) {
            this.queue = queue;
        }
        
        @Override
        public void run() {
            try {
                while (true) {
                    Task task = queue.take();
                    if (task == Task.POISON_PILL) {
                        break;
                    }
                    
                    System.out.println(Thread.currentThread().getName() + 
                        " processing " + task.getName());
                    Thread.sleep(500); // Simulate work
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
    
    static class Task {
        public static final Task POISON_PILL = new Task("POISON_PILL");
        
        private final String name;
        
        public Task(String name) {
            this.name = name;
        }
        
        public String getName() {
            return name;
        }
    }
    
    // DelayQueue example
    static class DelayedTask implements Delayed {
        private final String name;
        private final long startTime;
        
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
            return Long.compare(this.startTime, ((DelayedTask) other).startTime);
        }
        
        @Override
        public String toString() {
            return name;
        }
    }
}
```

## CopyOnWriteArrayList

CopyOnWriteArrayList is optimized for scenarios with many reads and few writes.

```java
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
import java.util.Iterator;

public class CopyOnWriteExample {
    
    public void demonstrateCopyOnWrite() {
        CopyOnWriteArrayList<String> list = new CopyOnWriteArrayList<>();
        
        // Add initial elements
        list.add("item1");
        list.add("item2");
        list.add("item3");
        
        // Multiple readers can iterate safely
        Thread reader1 = new Thread(() -> {
            for (int i = 0; i < 5; i++) {
                System.out.println("Reader1 iteration " + i);
                for (String item : list) {
                    System.out.println("  " + item);
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }, "Reader1");
        
        Thread reader2 = new Thread(() -> {
            Iterator<String> iterator = list.iterator();
            while (iterator.hasNext()) {
                System.out.println("Reader2: " + iterator.next());
                try {
                    Thread.sleep(150);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }, "Reader2");
        
        // Writer modifies the list
        Thread writer = new Thread(() -> {
            try {
                Thread.sleep(200);
                list.add("item4");
                System.out.println("Writer added item4");
                
                Thread.sleep(300);
                list.remove("item1");
                System.out.println("Writer removed item1");
                
                Thread.sleep(200);
                list.add("item5");
                System.out.println("Writer added item5");
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Writer");
        
        reader1.start();
        reader2.start();
        writer.start();
        
        try {
            reader1.join();
            reader2.join();
            writer.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        System.out.println("Final list: " + list);
    }
    
    // Use case: Event listeners
    public static class EventPublisher {
        private final CopyOnWriteArrayList<EventListener> listeners = new CopyOnWriteArrayList<>();
        
        public void addListener(EventListener listener) {
            listeners.add(listener);
        }
        
        public void removeListener(EventListener listener) {
            listeners.remove(listener);
        }
        
        public void publishEvent(String event) {
            // Safe iteration even if listeners are added/removed concurrently
            for (EventListener listener : listeners) {
                listener.onEvent(event);
            }
        }
    }
    
    interface EventListener {
        void onEvent(String event);
    }
}
```

## ConcurrentSkipListMap

ConcurrentSkipListMap provides a concurrent sorted map implementation.

```java
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.NavigableMap;

public class ConcurrentSkipListMapExample {
    
    public void demonstrateSkipListMap() {
        ConcurrentSkipListMap<Integer, String> map = new ConcurrentSkipListMap<>();
        
        // Add elements
        map.put(3, "three");
        map.put(1, "one");
        map.put(4, "four");
        map.put(2, "two");
        map.put(5, "five");
        
        System.out.println("Sorted map: " + map);
        
        // Navigation operations
        System.out.println("First key: " + map.firstKey());
        System.out.println("Last key: " + map.lastKey());
        System.out.println("Lower key than 3: " + map.lowerKey(3));
        System.out.println("Higher key than 3: " + map.higherKey(3));
        
        // Submap operations
        NavigableMap<Integer, String> subMap = map.subMap(2, true, 4, true);
        System.out.println("Submap [2,4]: " + subMap);
        
        // Head and tail maps
        NavigableMap<Integer, String> headMap = map.headMap(3, false);
        NavigableMap<Integer, String> tailMap = map.tailMap(3, true);
        System.out.println("Head map (< 3): " + headMap);
        System.out.println("Tail map (>= 3): " + tailMap);
    }
    
    // Use case: Time-based data storage
    public static class TimeSeriesData {
        private final ConcurrentSkipListMap<Long, Double> data = new ConcurrentSkipListMap<>();
        
        public void addDataPoint(long timestamp, double value) {
            data.put(timestamp, value);
        }
        
        public NavigableMap<Long, Double> getDataInRange(long startTime, long endTime) {
            return data.subMap(startTime, true, endTime, true);
        }
        
        public Double getLatestValue() {
            return data.isEmpty() ? null : data.lastEntry().getValue();
        }
        
        public Double getEarliestValue() {
            return data.isEmpty() ? null : data.firstEntry().getValue();
        }
        
        public void removeOldData(long cutoffTime) {
            NavigableMap<Long, Double> oldData = data.headMap(cutoffTime, false);
            oldData.clear();
        }
    }
}
```

## Atomic Classes

Atomic classes provide lock-free thread-safe operations on single variables.

### Basic Atomic Classes

```java
import java.util.concurrent.atomic.*;

public class AtomicClassesExample {
    
    public void basicAtomicOperations() {
        AtomicInteger atomicInt = new AtomicInteger(0);
        AtomicLong atomicLong = new AtomicLong(0L);
        AtomicBoolean atomicBoolean = new AtomicBoolean(false);
        AtomicReference<String> atomicRef = new AtomicReference<>("initial");
        
        // Basic operations
        int newValue = atomicInt.incrementAndGet(); // ++i
        int oldValue = atomicInt.getAndIncrement(); // i++
        int decremented = atomicInt.decrementAndGet(); // --i
        int oldDecremented = atomicInt.getAndDecrement(); // i--
        
        // Add and get
        int added = atomicInt.addAndGet(5); // i += 5
        int oldAdded = atomicInt.getAndAdd(3); // temp = i; i += 3; return temp
        
        // Compare and swap
        boolean swapped = atomicInt.compareAndSet(10, 20); // if (i == 10) { i = 20; return true; }
        
        // Set and get
        int previous = atomicInt.getAndSet(100); // temp = i; i = 100; return temp
        
        System.out.println("Final atomic int value: " + atomicInt.get());
        
        // Atomic reference operations
        String oldRef = atomicRef.getAndSet("new value");
        boolean refSwapped = atomicRef.compareAndSet("new value", "newer value");
        
        System.out.println("Atomic reference: " + atomicRef.get());
    }
    
    // Counter using atomic operations
    public static class AtomicCounter {
        private final AtomicInteger count = new AtomicInteger(0);
        
        public void increment() {
            count.incrementAndGet();
        }
        
        public void decrement() {
            count.decrementAndGet();
        }
        
        public int getValue() {
            return count.get();
        }
        
        public boolean compareAndSet(int expected, int update) {
            return count.compareAndSet(expected, update);
        }
    }
    
    // ID generator using atomic operations
    public static class AtomicIdGenerator {
        private final AtomicLong nextId = new AtomicLong(1);
        
        public long generateId() {
            return nextId.getAndIncrement();
        }
        
        public long getCurrentId() {
            return nextId.get();
        }
    }
}
```

### Advanced Atomic Operations

```java
import java.util.concurrent.atomic.*;

public class AdvancedAtomicOperations {
    
    public void atomicArrayOperations() {
        AtomicIntegerArray atomicArray = new AtomicIntegerArray(10);
        
        // Initialize array
        for (int i = 0; i < atomicArray.length(); i++) {
            atomicArray.set(i, i * 10);
        }
        
        // Atomic operations on array elements
        int oldValue = atomicArray.getAndSet(5, 999);
        boolean swapped = atomicArray.compareAndSet(3, 30, 333);
        int incremented = atomicArray.incrementAndGet(7);
        
        System.out.println("Array element 5: " + atomicArray.get(5));
        System.out.println("Array element 3: " + atomicArray.get(3));
        System.out.println("Array element 7: " + atomicArray.get(7));
    }
    
    public void atomicFieldUpdaters() {
        // AtomicFieldUpdater for updating fields of other classes
        AtomicIntegerFieldUpdater<Counter> updater = 
            AtomicIntegerFieldUpdater.newUpdater(Counter.class, "value");
        
        Counter counter = new Counter();
        
        // Update field atomically
        int newValue = updater.incrementAndGet(counter);
        boolean swapped = updater.compareAndSet(counter, newValue, 100);
        
        System.out.println("Counter value: " + counter.value);
    }
    
    public void longAdderExample() {
        LongAdder adder = new LongAdder();
        
        // Multiple threads can add concurrently with better performance than AtomicLong
        Thread[] threads = new Thread[10];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 1000; j++) {
                    adder.increment();
                }
            });
        }
        
        for (Thread thread : threads) {
            thread.start();
        }
        
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        System.out.println("LongAdder sum: " + adder.sum()); // Should be 10000
    }
    
    public void longAccumulatorExample() {
        // LongAccumulator with custom binary operator
        LongAccumulator accumulator = new LongAccumulator(Long::max, Long.MIN_VALUE);
        
        // Multiple threads finding maximum value
        Thread[] threads = new Thread[5];
        for (int i = 0; i < threads.length; i++) {
            final int threadId = i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 100; j++) {
                    long value = threadId * 100 + j;
                    accumulator.accumulate(value);
                }
            });
        }
        
        for (Thread thread : threads) {
            thread.start();
        }
        
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        System.out.println("Maximum value: " + accumulator.get());
    }
    
    static class Counter {
        volatile int value = 0; // Must be volatile for AtomicFieldUpdater
    }
}
```

## Lock-Free Programming

Lock-free programming uses atomic operations to achieve thread safety without locks.

```java
import java.util.concurrent.atomic.AtomicReference;

public class LockFreeExamples {
    
    // Lock-free stack implementation
    public static class LockFreeStack<T> {
        private final AtomicReference<Node<T>> head = new AtomicReference<>();
        
        public void push(T item) {
            Node<T> newNode = new Node<>(item);
            Node<T> currentHead;
            
            do {
                currentHead = head.get();
                newNode.next = currentHead;
            } while (!head.compareAndSet(currentHead, newNode));
        }
        
        public T pop() {
            Node<T> currentHead;
            Node<T> newHead;
            
            do {
                currentHead = head.get();
                if (currentHead == null) {
                    return null; // Stack is empty
                }
                newHead = currentHead.next;
            } while (!head.compareAndSet(currentHead, newHead));
            
            return currentHead.item;
        }
        
        public boolean isEmpty() {
            return head.get() == null;
        }
        
        private static class Node<T> {
            final T item;
            volatile Node<T> next;
            
            Node(T item) {
                this.item = item;
            }
        }
    }
    
    // Lock-free counter with backoff
    public static class LockFreeCounter {
        private final AtomicInteger count = new AtomicInteger(0);
        
        public void increment() {
            while (true) {
                int current = count.get();
                if (count.compareAndSet(current, current + 1)) {
                    break;
                }
                // Backoff strategy
                Thread.yield();
            }
        }
        
        public int getValue() {
            return count.get();
        }
    }
    
    // ABA problem demonstration and solution
    public static class ABAExample {
        private final AtomicReference<Node> head = new AtomicReference<>();
        
        // Problematic pop operation (ABA problem)
        public Node problematicPop() {
            Node currentHead;
            Node newHead;
            
            do {
                currentHead = head.get(); // A
                if (currentHead == null) return null;
                newHead = currentHead.next; // B
                // Another thread might: pop A, pop B, push A back
                // Now head is A again, but A.next might be different!
            } while (!head.compareAndSet(currentHead, newHead)); // Succeeds but corrupted
            
            return currentHead;
        }
        
        // Solution: Use versioned references or hazard pointers
        private final AtomicReference<VersionedNode> versionedHead = new AtomicReference<>();
        
        public Node safePop() {
            VersionedNode currentHead;
            VersionedNode newHead;
            
            do {
                currentHead = versionedHead.get();
                if (currentHead == null || currentHead.node == null) return null;
                
                newHead = new VersionedNode(currentHead.node.next, currentHead.version + 1);
            } while (!versionedHead.compareAndSet(currentHead, newHead));
            
            return currentHead.node;
        }
        
        static class Node {
            volatile Node next;
            final Object data;
            
            Node(Object data) {
                this.data = data;
            }
        }
        
        static class VersionedNode {
            final Node node;
            final long version;
            
            VersionedNode(Node node, long version) {
                this.node = node;
                this.version = version;
            }
        }
    }
    
    public void demonstrateLockFreeStack() {
        LockFreeStack<Integer> stack = new LockFreeStack<>();
        
        // Multiple threads pushing and popping
        Thread[] pushers = new Thread[5];
        Thread[] poppers = new Thread[3];
        
        for (int i = 0; i < pushers.length; i++) {
            final int threadId = i;
            pushers[i] = new Thread(() -> {
                for (int j = 0; j < 100; j++) {
                    stack.push(threadId * 100 + j);
                }
            }, "Pusher-" + i);
        }
        
        for (int i = 0; i < poppers.length; i++) {
            poppers[i] = new Thread(() -> {
                Integer value;
                while ((value = stack.pop()) != null) {
                    System.out.println("Popped: " + value);
                }
            }, "Popper-" + i);
        }
        
        // Start pushers first
        for (Thread pusher : pushers) {
            pusher.start();
        }
        
        // Wait a bit, then start poppers
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        for (Thread popper : poppers) {
            popper.start();
        }
        
        // Wait for completion
        try {
            for (Thread pusher : pushers) {
                pusher.join();
            }
            for (Thread popper : poppers) {
                popper.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        System.out.println("Stack empty: " + stack.isEmpty());
    }
}
```

## Performance Comparisons

```java
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class PerformanceComparison {
    
    public void compareCollectionPerformance() throws InterruptedException {
        int numThreads = 10;
        int operationsPerThread = 100000;
        
        // Test different map implementations
        testMapPerformance("HashMap (synchronized)", 
            Collections.synchronizedMap(new HashMap<>()), numThreads, operationsPerThread);
        
        testMapPerformance("ConcurrentHashMap", 
            new ConcurrentHashMap<>(), numThreads, operationsPerThread);
        
        // Test different counter implementations
        testCounterPerformance("Synchronized counter", 
            new SynchronizedCounter(), numThreads, operationsPerThread);
        
        testCounterPerformance("Atomic counter", 
            new AtomicCounterImpl(), numThreads, operationsPerThread);
    }
    
    private void testMapPerformance(String name, Map<Integer, Integer> map, 
                                   int numThreads, int operationsPerThread) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch latch = new CountDownLatch(numThreads);
        
        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < numThreads; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < operationsPerThread; j++) {
                        int key = threadId * operationsPerThread + j;
                        map.put(key, key);
                        map.get(key);
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await();
        long endTime = System.currentTimeMillis();
        
        executor.shutdown();
        
        System.out.printf("%s: %d ms, final size: %d%n", 
            name, endTime - startTime, map.size());
    }
    
    private void testCounterPerformance(String name, Counter counter, 
                                       int numThreads, int operationsPerThread) throws InterruptedException {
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
        
        System.out.printf("%s: %d ms, final value: %d%n", 
            name, endTime - startTime, counter.getValue());
    }
    
    interface Counter {
        void increment();
        int getValue();
    }
    
    static class SynchronizedCounter implements Counter {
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
    
    static class AtomicCounterImpl implements Counter {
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

## Summary

Concurrent collections and atomic classes provide high-performance thread-safe alternatives to traditional synchronization:

**Concurrent Collections:**
- **ConcurrentHashMap**: High-performance concurrent map
- **BlockingQueue**: Producer-consumer patterns
- **CopyOnWriteArrayList**: Read-heavy scenarios
- **ConcurrentSkipListMap**: Concurrent sorted map

**Atomic Classes:**
- **AtomicInteger/Long/Boolean**: Lock-free primitive operations
- **AtomicReference**: Lock-free object references
- **LongAdder/LongAccumulator**: High-performance counters
- **AtomicFieldUpdater**: Update fields atomically

**Benefits:**
- Better performance than synchronized collections
- Lock-free programming reduces contention
- Scalable with increasing thread count
- Reduced risk of deadlocks

Choose the appropriate concurrent collection or atomic class based on your specific use case and performance requirements.

Next: [Best Practices and Common Pitfalls](06-Best-Practices-Pitfalls.md)