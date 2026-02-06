/**
 * Thread Lifecycle and State Demonstration
 * Shows different thread states and transitions
 */
public class ThreadLifecycleDemo {
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== Thread Lifecycle Demo ===");
        
        // Create a thread (NEW state)
        Thread worker = new Thread(new LifecycleWorker(), "Lifecycle-Worker");
        System.out.println("1. Thread created - State: " + worker.getState());
        
        // Start the thread (RUNNABLE state)
        worker.start();
        System.out.println("2. Thread started - State: " + worker.getState());
        
        // Let it run for a bit
        Thread.sleep(1000);
        System.out.println("3. Thread running - State: " + worker.getState());
        
        // Wait for thread to complete
        worker.join();
        System.out.println("4. Thread completed - State: " + worker.getState());
        
        // Demonstrate thread interruption
        System.out.println("\n--- Thread Interruption Demo ---");
        Thread interruptibleWorker = new Thread(new InterruptibleWorker(), "Interruptible-Worker");
        interruptibleWorker.start();
        
        Thread.sleep(2000); // Let it run for 2 seconds
        System.out.println("Interrupting the worker thread...");
        interruptibleWorker.interrupt();
        
        interruptibleWorker.join();
        System.out.println("Interruptible worker completed");
    }
    
    static class LifecycleWorker implements Runnable {
        @Override
        public void run() {
            System.out.println("Worker thread started - ID: " + Thread.currentThread().getId());
            
            try {
                // RUNNABLE state - actively executing
                for (int i = 1; i <= 3; i++) {
                    System.out.println("Working on task " + i);
                    Thread.sleep(800); // TIMED_WAITING state during sleep
                }
                
                // Simulate waiting for a resource
                System.out.println("Simulating resource wait...");
                synchronized (this) {
                    wait(1000); // WAITING state
                }
                
            } catch (InterruptedException e) {
                System.out.println("Worker was interrupted");
                Thread.currentThread().interrupt();
            }
            
            System.out.println("Worker thread finishing");
        }
    }
    
    static class InterruptibleWorker implements Runnable {
        @Override
        public void run() {
            System.out.println("Interruptible worker started");
            
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    System.out.println("Working... (can be interrupted)");
                    Thread.sleep(500);
                }
            } catch (InterruptedException e) {
                System.out.println("Received interrupt signal - cleaning up");
                Thread.currentThread().interrupt(); // Restore interrupt status
            }
            
            System.out.println("Interruptible worker stopped gracefully");
        }
    }
}