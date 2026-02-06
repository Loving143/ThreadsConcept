import java.util.*;

/**
 * Simple demonstration of thread.join() concept
 * 
 * This application shows how join() works in a real-time scenario:
 * 1. Multiple worker threads perform tasks concurrently
 * 2. Main thread uses join() to wait for all workers to complete
 * 3. Processing continues only after all workers finish
 */
public class SimpleJoinDemo {
    
    public static void main(String[] args) {
        SimpleJoinDemo demo = new SimpleJoinDemo();
        demo.demonstrateJoin();
    }
    
    public void demonstrateJoin() {
        System.out.println("=== Thread Join() Demonstration ===");
        System.out.println("Starting multiple worker threads...\n");
        
        // Create multiple worker threads
        WorkerThread[] workers = {
            new WorkerThread("Database-Backup", 3000, 1),
            new WorkerThread("File-Processing", 2500, 2),
            new WorkerThread("Data-Analysis", 4000, 3),
            new WorkerThread("Report-Generation", 3500, 4),
            new WorkerThread("Email-Notifications", 1500, 5)
        };
        
        // Stage 1: Start all worker threads
        System.out.println("Stage 1: Starting all worker threads concurrently...");
        long startTime = System.currentTimeMillis();
        
        for (WorkerThread worker : workers) {
            worker.start();
            System.out.println("  Started: " + worker.getTaskName());
        }
        
        System.out.println("\nStage 2: All threads started. Main thread continuing other work...");
        
        // Main thread can do other work while workers are running
        doMainThreadWork();
        
        // Stage 3: Use join() to wait for all workers to complete
        System.out.println("\nStage 3: Waiting for all workers to complete using join()...");
        
        for (WorkerThread worker : workers) {
            try {
                System.out.println("  Waiting for: " + worker.getTaskName() + "...");
                
                // join() blocks until this specific thread completes
                worker.join();
                
                System.out.println("  [JOINED] " + worker.getTaskName() + 
                    " completed in " + worker.getExecutionTime() + "ms");
                
            } catch (InterruptedException e) {
                System.err.println("  [ERROR] Interrupted while waiting for: " + worker.getTaskName());
                Thread.currentThread().interrupt();
                return;
            }
        }
        
        long totalTime = System.currentTimeMillis() - startTime;
        
        // Stage 4: All workers completed - proceed with final processing
        System.out.println("\n" + "=".repeat(50));
        System.out.println("ALL WORKERS COMPLETED!");
        System.out.println("Total execution time: " + totalTime + "ms");
        System.out.println("=".repeat(50));
        
        // Stage 5: Process results (only possible after all workers finish)
        processResults(workers);
        
        System.out.println("\n[SUCCESS] All stages completed!");
    }
    
    private void doMainThreadWork() {
        System.out.println("  Main thread doing other work while workers run...");
        
        for (int i = 1; i <= 3; i++) {
            try {
                Thread.sleep(800);
                System.out.println("  Main thread task " + i + " completed");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        
        System.out.println("  Main thread finished its independent work");
    }
    
    private void processResults(WorkerThread[] workers) {
        System.out.println("\nStage 5: Processing results from all workers...");
        
        int successCount = 0;
        int failureCount = 0;
        long totalWorkTime = 0;
        
        for (WorkerThread worker : workers) {
            if (worker.isSuccessful()) {
                successCount++;
                totalWorkTime += worker.getExecutionTime();
                System.out.println("  [OK] " + worker.getTaskName() + 
                    " - " + worker.getResult());
            } else {
                failureCount++;
                System.out.println("  [FAIL] " + worker.getTaskName() + 
                    " - " + worker.getErrorMessage());
            }
        }
        
        System.out.println("\nSummary:");
        System.out.println("  Successful tasks: " + successCount);
        System.out.println("  Failed tasks: " + failureCount);
        System.out.println("  Average task time: " + (totalWorkTime / workers.length) + "ms");
    }
}

/**
 * Worker thread that simulates a long-running task
 */
class WorkerThread extends Thread {
    private final String taskName;
    private final int expectedDurationMs;
    private final int workerId;
    private long executionTime;
    private boolean successful;
    private String result;
    private String errorMessage;
    private long startTime;
    
    public WorkerThread(String taskName, int expectedDurationMs, int workerId) {
        super("Worker-" + workerId);
        this.taskName = taskName;
        this.expectedDurationMs = expectedDurationMs;
        this.workerId = workerId;
    }
    
    @Override
    public void run() {
        startTime = System.currentTimeMillis();
        
        try {
            System.out.println("[START] Worker-" + workerId + " (" + taskName + ") started");
            
            // Simulate work with progress updates
            performWork();
            
            executionTime = System.currentTimeMillis() - startTime;
            successful = true;
            result = "Task completed successfully";
            
            System.out.println("[COMPLETE] Worker-" + workerId + " (" + taskName + 
                ") finished in " + executionTime + "ms");
                
        } catch (InterruptedException e) {
            executionTime = System.currentTimeMillis() - startTime;
            successful = false;
            errorMessage = "Task was interrupted";
            System.out.println("[INTERRUPTED] Worker-" + workerId + " (" + taskName + ") interrupted");
            Thread.currentThread().interrupt();
            
        } catch (Exception e) {
            executionTime = System.currentTimeMillis() - startTime;
            successful = false;
            errorMessage = "Task failed: " + e.getMessage();
            System.out.println("[ERROR] Worker-" + workerId + " (" + taskName + 
                ") failed: " + e.getMessage());
        }
    }
    
    private void performWork() throws InterruptedException {
        Random random = new Random();
        
        // Simulate variable work duration
        int actualDuration = expectedDurationMs + random.nextInt(1000) - 500; // ±500ms variance
        actualDuration = Math.max(500, actualDuration); // Minimum 500ms
        
        int steps = 5;
        int stepDuration = actualDuration / steps;
        
        for (int step = 1; step <= steps; step++) {
            Thread.sleep(stepDuration);
            
            // Show progress
            double progress = (double) step / steps * 100;
            System.out.println("[PROGRESS] Worker-" + workerId + " (" + taskName + 
                "): " + String.format("%.0f", progress) + "% complete");
            
            // Check for interruption
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("Work cancelled");
            }
            
            // Simulate occasional failures
            if (random.nextDouble() < 0.05) { // 5% chance of failure
                throw new RuntimeException("Simulated task failure");
            }
        }
    }
    
    public String getTaskName() {
        return taskName;
    }
    
    public long getExecutionTime() {
        return executionTime;
    }
    
    public boolean isSuccessful() {
        return successful;
    }
    
    public String getResult() {
        return result;
    }
    
    public String getErrorMessage() {
        return errorMessage;
    }
}

/**
 * Demonstration of join() with timeout
 */
class JoinWithTimeoutDemo {
    
    public static void demonstrateJoinWithTimeout() {
        System.out.println("\n=== Join with Timeout Demonstration ===");
        
        // Create a potentially long-running task
        LongRunningTask longTask = new LongRunningTask("Long-Process", 8000);
        
        System.out.println("Starting long-running task...");
        longTask.start();
        
        try {
            // Wait maximum 5 seconds for the task to complete
            boolean completedInTime = longTask.join(5000);
            
            if (completedInTime) {
                System.out.println("[SUCCESS] Task completed within timeout");
                System.out.println("Result: " + longTask.getResult());
            } else {
                System.out.println("[TIMEOUT] Task did not complete within 5 seconds");
                System.out.println("Interrupting the task...");
                
                longTask.interrupt();
                
                // Wait a bit more for cleanup
                longTask.join(1000);
                
                System.out.println("Task status: " + 
                    (longTask.isSuccessful() ? "Completed" : "Interrupted"));
            }
            
        } catch (InterruptedException e) {
            System.err.println("[ERROR] Main thread was interrupted");
            Thread.currentThread().interrupt();
        }
    }
    
    public static void main(String[] args) {
        // First run the basic join demo
        SimpleJoinDemo demo = new SimpleJoinDemo();
        demo.demonstrateJoin();
        
        // Then demonstrate join with timeout
        demonstrateJoinWithTimeout();
    }
}

/**
 * Task that might take a long time to complete
 */
class LongRunningTask extends Thread {
    private final String taskName;
    private final int durationMs;
    private boolean successful = false;
    private String result;
    
    public LongRunningTask(String taskName, int durationMs) {
        super(taskName);
        this.taskName = taskName;
        this.durationMs = durationMs;
    }
    
    @Override
    public void run() {
        try {
            System.out.println("[LONG-TASK] " + taskName + " started (expected duration: " + 
                durationMs + "ms)");
            
            // Simulate long-running work with periodic checks
            int steps = 10;
            int stepDuration = durationMs / steps;
            
            for (int i = 1; i <= steps; i++) {
                Thread.sleep(stepDuration);
                
                System.out.println("[LONG-TASK] " + taskName + " progress: " + 
                    (i * 10) + "%");
                
                if (Thread.currentThread().isInterrupted()) {
                    System.out.println("[LONG-TASK] " + taskName + " interrupted at " + 
                        (i * 10) + "%");
                    return;
                }
            }
            
            successful = true;
            result = "Long task completed successfully";
            System.out.println("[LONG-TASK] " + taskName + " completed");
            
        } catch (InterruptedException e) {
            System.out.println("[LONG-TASK] " + taskName + " was interrupted");
            Thread.currentThread().interrupt();
        }
    }
    
    public boolean isSuccessful() {
        return successful;
    }
    
    public String getResult() {
        return result;
    }
}