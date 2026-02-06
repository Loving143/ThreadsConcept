/**
 * Thread Synchronization and Race Condition Demonstration
 * Shows problems without synchronization and solutions
 */
public class ThreadSynchronizationDemo {
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== Thread Synchronization Demo ===");
        
        // Demo 1: Race condition without synchronization
        System.out.println("\n1. Race Condition Demo (Unsafe):");
        UnsafeCounter unsafeCounter = new UnsafeCounter();
        runCounterTest(unsafeCounter, "Unsafe");
        
        // Demo 2: Synchronized solution
        System.out.println("\n2. Synchronized Counter (Safe):");
        SafeCounter safeCounter = new SafeCounter();
        runCounterTest(safeCounter, "Safe");
        
        // Demo 3: Producer-Consumer pattern
        System.out.println("\n3. Producer-Consumer Pattern:");
        SharedBuffer buffer = new SharedBuffer(5);
        
        Thread producer = new Thread(new Producer(buffer), "Producer");
        Thread consumer = new Thread(new Consumer(buffer), "Consumer");
        
        producer.start();
        consumer.start();
        
        producer.join();
        consumer.join();
    }
    
    private static void runCounterTest(Counter counter, String type) throws InterruptedException {
        Thread[] threads = new Thread[3];
        
        // Create 3 threads that increment counter
        for (int i = 0; i < 3; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 1000; j++) {
                    counter.increment();
                }
            }, type + "-Thread-" + (i + 1));
        }
        
        // Start all threads
        for (Thread thread : threads) {
            thread.start();
        }
        
        // Wait for completion
        for (Thread thread : threads) {
            thread.join();
        }
        
        System.out.println(type + " Counter final value: " + counter.getValue() + 
            " (Expected: 3000)");
    }
}

// Interface for counter implementations
interface Counter {
    void increment();
    int getValue();
}

// Unsafe counter - demonstrates race condition
class UnsafeCounter implements Counter {
    private int count = 0;
    
    @Override
    public void increment() {
        // This is not atomic - can cause race conditions
        count++; // Actually: read count, add 1, write back
    }
    
    @Override
    public int getValue() {
        return count;
    }
}

// Safe counter using synchronization
class SafeCounter implements Counter {
    private int count = 0;
    
    @Override
    public synchronized void increment() {
        count++; // Now atomic due to synchronization
    }
    
    @Override
    public synchronized int getValue() {
        return count;
    }
}

// Shared buffer for producer-consumer
class SharedBuffer {
    private final int[] buffer;
    private int count = 0;
    private int in = 0;
    private int out = 0;
    
    public SharedBuffer(int size) {
        buffer = new int[size];
    }
    
    public synchronized void produce(int item) throws InterruptedException {
        while (count == buffer.length) {
            System.out.println("Buffer full - Producer waiting");
            wait(); // Wait until space available
        }
        
        buffer[in] = item;
        in = (in + 1) % buffer.length;
        count++;
        
        System.out.println("Produced: " + item + " (Buffer size: " + count + ")");
        notifyAll(); // Notify waiting consumers
    }
    
    public synchronized int consume() throws InterruptedException {
        while (count == 0) {
            System.out.println("Buffer empty - Consumer waiting");
            wait(); // Wait until items available
        }
        
        int item = buffer[out];
        out = (out + 1) % buffer.length;
        count--;
        
        System.out.println("Consumed: " + item + " (Buffer size: " + count + ")");
        notifyAll(); // Notify waiting producers
        
        return item;
    }
}

class Producer implements Runnable {
    private final SharedBuffer buffer;
    
    public Producer(SharedBuffer buffer) {
        this.buffer = buffer;
    }
    
    @Override
    public void run() {
        try {
            for (int i = 1; i <= 10; i++) {
                buffer.produce(i);
                Thread.sleep(200); // Simulate production time
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("Producer finished");
    }
}

class Consumer implements Runnable {
    private final SharedBuffer buffer;
    
    public Consumer(SharedBuffer buffer) {
        this.buffer = buffer;
    }
    
    @Override
    public void run() {
        try {
            for (int i = 1; i <= 10; i++) {
                buffer.consume();
                Thread.sleep(300); // Simulate consumption time
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("Consumer finished");
    }
}