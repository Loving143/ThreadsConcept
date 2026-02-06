/**
 * Thread Memory and JVM Level Demonstration
 * Shows how threads interact with memory, stack, and heap
 */
public class ThreadMemoryDemo {
    
    // Shared data in heap memory
    private static int sharedCounter = 0;
    private static final Object lock = new Object();
    
    public static void main(String[] args) {
        System.out.println("=== Thread Memory and JVM Demo ===");
        
        // Create threads that will access shared and local memory
        Thread thread1 = new Thread(new MemoryWorker("Thread-1"), "Thread-1");
        Thread thread2 = new Thread(new MemoryWorker("Thread-2"), "Thread-2");
        Thread thread3 = new Thread(new MemoryWorker("Thread-3"), "Thread-3");
        
        System.out.println("Starting threads...");
        thread1.start();
        thread2.start();
        thread3.start();
        
        try {
            thread1.join();
            thread2.join();
            thread3.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        System.out.println("\nFinal shared counter value: " + sharedCounter);
        System.out.println("Expected value: 30 (3 threads × 10 increments each)");
    }
    
    static class MemoryWorker implements Runnable {
        private String workerName;
        
        public MemoryWorker(String name) {
            this.workerName = name;
        }
        
        @Override
        public void run() {
            // Local variables - stored in thread's stack
            int localCounter = 0;
            String localData = "Local to " + workerName;
            
            System.out.println(workerName + " started with local data: " + localData);
            
            for (int i = 0; i < 10; i++) {
                // Increment local counter (thread-safe, in stack)
                localCounter++;
                
                // Access shared memory (heap) - needs synchronization
                synchronized (lock) {
                    sharedCounter++;
                    System.out.println(workerName + " - Local: " + localCounter + 
                        ", Shared: " + sharedCounter + 
                        " [Thread ID: " + Thread.currentThread().getId() + "]");
                }
                
                try {
                    Thread.sleep(100); // Small delay to see interleaving
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            
            System.out.println(workerName + " completed. Final local counter: " + localCounter);
        }
    }
}