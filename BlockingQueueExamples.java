import java.util.concurrent.*;
import java.util.*;

/**
 * Comprehensive BlockingQueue Examples
 * Demonstrates different types of BlockingQueues
 */
public class BlockingQueueExamples {
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== BlockingQueue Examples ===\n");
        
        // Example 1: ArrayBlockingQueue
        System.out.println("1. ArrayBlockingQueue Example:");
        arrayBlockingQueueExample();
        Thread.sleep(2000);
        
        // Example 2: LinkedBlockingQueue
        System.out.println("\n2. LinkedBlockingQueue Example:");
        linkedBlockingQueueExample();
        Thread.sleep(2000);
        
        // Example 3: PriorityBlockingQueue
        System.out.println("\n3. PriorityBlockingQueue Example:");
        priorityBlockingQueueExample();
        Thread.sleep(2000);
        
        // Example 4: SynchronousQueue
        System.out.println("\n4. SynchronousQueue Example:");
        synchronousQueueExample();
        Thread.sleep(3000);
        
        System.out.println("\n=== All Examples Completed ===");
    }
    
    // Example 1: ArrayBlockingQueue - Fixed capacity
    static void arrayBlockingQueueExample() throws InterruptedException {
        BlockingQueue<String> queue = new ArrayBlockingQueue<>(3);
        
        System.out.println("  Capacity: 3");
        System.out.println("  Adding items...");
        
        queue.put("Item1");
        queue.put("Item2");
        queue.put("Item3");
        
        System.out.println("  Queue full! Size: " + queue.size());
        
        // Try non-blocking add
        boolean added = queue.offer("Item4");
        System.out.println("  Trying to add Item4: " + (added ? "Success" : "Failed (queue full)"));
        
        // Remove one
        String item = queue.take();
        System.out.println("  Removed: " + item);
        
        // Now can add
        queue.put("Item4");
        System.out.println("  Added Item4. Size: " + queue.size());
    }
    
    // Example 2: LinkedBlockingQueue - Optionally bounded
    static void linkedBlockingQueueExample() throws InterruptedException {
        BlockingQueue<Integer> queue = new LinkedBlockingQueue<>(5);
        
        // Producer thread
        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 10; i++) {
                    queue.put(i);
                    System.out.println("  Produced: " + i + " (Queue size: " + queue.size() + ")");
                    Thread.sleep(200);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Producer");
        
        // Consumer thread
        Thread consumer = new Thread(() -> {
            try {
                for (int i = 1; i <= 10; i++) {
                    Integer item = queue.take();
                    System.out.println("  Consumed: " + item);
                    Thread.sleep(300);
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
    
    // Example 3: PriorityBlockingQueue - Priority ordering
    static void priorityBlockingQueueExample() throws InterruptedException {
        BlockingQueue<PriorityTask> queue = new PriorityBlockingQueue<>();
        
        // Add tasks with different priorities
        queue.put(new PriorityTask("Low Priority Task", 1));
        queue.put(new PriorityTask("High Priority Task", 10));
        queue.put(new PriorityTask("Medium Priority Task", 5));
        queue.put(new PriorityTask("Critical Task", 20));
        
        System.out.println("  Tasks added in random order");
        System.out.println("  Taking tasks by priority:");
        
        // Take tasks - will come out in priority order
        while (!queue.isEmpty()) {
            PriorityTask task = queue.take();
            System.out.println("  Executing: " + task);
        }
    }
    
    // Example 4: SynchronousQueue - Direct handoff
    static void synchronousQueueExample() throws InterruptedException {
        BlockingQueue<String> queue = new SynchronousQueue<>();
        
        System.out.println("  Zero capacity - direct handoff");
        
        // Producer thread
        Thread producer = new Thread(() -> {
            try {
                System.out.println("  Producer: Trying to put item...");
                queue.put("Direct Handoff Item");
                System.out.println("  Producer: Item handed off!");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Producer");
        
        // Consumer thread
        Thread consumer = new Thread(() -> {
            try {
                System.out.println("  Consumer: Waiting 2 seconds...");
                Thread.sleep(2000);
                System.out.println("  Consumer: Taking item...");
                String item = queue.take();
                System.out.println("  Consumer: Received: " + item);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Consumer");
        
        producer.start();
        Thread.sleep(100); // Let producer start first
        consumer.start();
        
        producer.join();
        consumer.join();
    }
}

/**
 * Task with priority for PriorityBlockingQueue
 */
class PriorityTask implements Comparable<PriorityTask> {
    private String name;
    private int priority;
    
    public PriorityTask(String name, int priority) {
        this.name = name;
        this.priority = priority;
    }
    
    @Override
    public int compareTo(PriorityTask other) {
        // Higher priority comes first
        return Integer.compare(other.priority, this.priority);
    }
    
    @Override
    public String toString() {
        return name + " (Priority: " + priority + ")";
    }
}

/**
 * Comparison of all BlockingQueue types
 */
class BlockingQueueComparison {
    public static void printComparison() {
        System.out.println("\n=== BlockingQueue Types Comparison ===\n");
        
        System.out.println("1. ArrayBlockingQueue:");
        System.out.println("   - Fixed capacity (bounded)");
        System.out.println("   - Array-based storage");
        System.out.println("   - FIFO ordering");
        System.out.println("   - Good for fixed-size buffers");
        
        System.out.println("\n2. LinkedBlockingQueue:");
        System.out.println("   - Optionally bounded");
        System.out.println("   - Linked node storage");
        System.out.println("   - FIFO ordering");
        System.out.println("   - Higher throughput than Array");
        
        System.out.println("\n3. PriorityBlockingQueue:");
        System.out.println("   - Unbounded");
        System.out.println("   - Priority ordering");
        System.out.println("   - Elements must be Comparable");
        System.out.println("   - Good for task scheduling");
        
        System.out.println("\n4. DelayQueue:");
        System.out.println("   - Unbounded");
        System.out.println("   - Elements available after delay");
        System.out.println("   - Elements must implement Delayed");
        System.out.println("   - Good for scheduled tasks");
        
        System.out.println("\n5. SynchronousQueue:");
        System.out.println("   - Zero capacity");
        System.out.println("   - Direct handoff");
        System.out.println("   - No storage");
        System.out.println("   - Good for thread-to-thread transfer");
        
        System.out.println("\n6. LinkedTransferQueue:");
        System.out.println("   - Unbounded");
        System.out.println("   - Transfer capability");
        System.out.println("   - FIFO ordering");
        System.out.println("   - High performance");
    }
}