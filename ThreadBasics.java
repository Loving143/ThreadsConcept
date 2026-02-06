/**
 * Basic Threading Concepts Demonstration
 * Shows thread creation, execution, and simultaneous operation
 */
public class ThreadBasics {
    
    public static void main(String[] args) {
        System.out.println("=== Thread Creation and Execution Demo ===");
        System.out.println("Main thread: " + Thread.currentThread().getName());
        
        // Method 1: Extending Thread class
        CustomThread thread1 = new CustomThread("Worker-1");
        
        // Method 2: Implementing Runnable interface
        Thread thread2 = new Thread(new CustomRunnable("Worker-2"));
        
        // Method 3: Using lambda expression (Java 8+)
        Thread thread3 = new Thread(() -> {
            for (int i = 1; i <= 5; i++) {
                System.out.println("Lambda Thread executing step " + i + 
                    " [Thread: " + Thread.currentThread().getName() + "]");
                try {
                    Thread.sleep(800); // Simulate work
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "Lambda-Worker");
        
        System.out.println("\n--- Starting all threads ---");
        
        // Start threads - they will run simultaneously
        thread1.start();
        thread2.start();
        thread3.start();
        
        // Main thread continues executing
        for (int i = 1; i <= 3; i++) {
            System.out.println("Main thread working on task " + i);
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        // Wait for all threads to complete
        try {
            thread1.join();
            thread2.join();
            thread3.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        System.out.println("\n--- All threads completed ---");
    }
}

// Method 1: Extending Thread class
class CustomThread extends Thread {
    private String threadName;
    
    public CustomThread(String name) {
        this.threadName = name;
        setName(name); // Set thread name
    }
    
    @Override
    public void run() {
        System.out.println(threadName + " started");
        
        for (int i = 1; i <= 5; i++) {
            System.out.println(threadName + " executing step " + i + 
                " [Thread ID: " + Thread.currentThread().getId() + "]");
            
            try {
                Thread.sleep(600); // Simulate some work
            } catch (InterruptedException e) {
                System.out.println(threadName + " was interrupted");
                Thread.currentThread().interrupt();
                return;
            }
        }
        
        System.out.println(threadName + " completed");
    }
}

// Method 2: Implementing Runnable interface
class CustomRunnable implements Runnable {
    private String taskName;
    
    public CustomRunnable(String name) {
        this.taskName = name;
    }
    
    @Override
    public void run() {
        System.out.println(taskName + " started");
        
        for (int i = 1; i <= 5; i++) {
            System.out.println(taskName + " processing item " + i + 
                " [Thread: " + Thread.currentThread().getName() + "]");
            
            try {
                Thread.sleep(700); // Simulate processing time
            } catch (InterruptedException e) {
                System.out.println(taskName + " was interrupted");
                Thread.currentThread().interrupt();
                return;
            }
        }
        
        System.out.println(taskName + " finished");
    }
}