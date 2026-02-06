# Advanced Threading Concepts

## Table of Contents
1. [Thread Pools and Executor Framework](#thread-pools-and-executor-framework)
2. [Callable and Future](#callable-and-future)
3. [CompletableFuture](#completablefuture)
4. [Fork/Join Framework](#forkjoin-framework)
5. [Concurrent Collections](#concurrent-collections)
6. [Atomic Classes](#atomic-classes)
7. [Thread-Local Variables](#thread-local-variables)
8. [Lock-Free Programming](#lock-free-programming)

## Thread Pools and Executor Framework

Thread pools manage a collection of worker threads, reusing them to execute tasks efficiently.

### Why Use Thread Pools?

```java
// Problems with manual thread creation
public class ManualThreadProblems {
    public void processRequests() {
        for (int i = 0; i < 1000; i++) {
            // Creating new thread for each request - expensive!
            new Thread(() -> {
                // Process request
                handleRequest();
            }).start();
        }
        // 1000 threads created - resource intensive!
    }
    
    private void handleRequest() {
        // Simulate request processing
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

### Basic Thread Pool Usage

```java
import java.util.concurrent.*;

public class ThreadPoolExample {
    
    public void demonstrateThreadPools() {
        // Fixed thread pool - fixed number of threads
        ExecutorService fixedPool = Executors.newFixedThreadPool(5);
        
        // Cached thread pool - creates threads as needed
        ExecutorService cachedPool = Executors.newCachedThreadPool();
        
        // Single thread executor - one thread for sequential execution
        ExecutorService singleThread = Executors.newSingleThreadExecutor();
        
        // Scheduled thread pool - for delayed/periodic tasks
        ScheduledExecutorService scheduledPool = Executors.newScheduledThreadPool(3);
        
        try {
            // Submit tasks to fixed pool
            for (int i = 0; i < 10; i++) {
                final int taskId = i;
                fixedPool.submit(() -> {
                    System.out.println("Task " + taskId + " executed by " + 
                        Thread.currentThread().getName());
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
            
            // Schedule delayed task
            scheduledPool.schedule(() -> {
                System.out.println("Delayed task executed");
            }, 2, TimeUnit.SECONDS);
            
            // Schedule periodic task
            scheduledPool.scheduleAtFixedRate(() -> {
                System.out.println("Periodic task: " + System.currentTimeMillis());
            }, 0, 1, TimeUnit.SECONDS);
            
        } finally {
            // Always shutdown executors
            shutdownExecutor(fixedPool);
            shutdownExecutor(cachedPool);
            shutdownExecutor(singleThread);
            shutdownExecutor(scheduledPool);
        }
    }
    
    private void shutdownExecutor(ExecutorService executor) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
```

### Custom Thread Pool Configuration

```java
import java.util.concurrent.*;

public class CustomThreadPoolExample {
    
    public void createCustomThreadPool() {
        // Custom ThreadPoolExecutor
        ThreadPoolExecutor customPool = new ThreadPoolExecutor(
            2,                              // corePoolSize
            5,                              // maximumPoolSize
            60L,                            // keepAliveTime
            TimeUnit.SECONDS,               // time unit
            new LinkedBlockingQueue<>(10),  // work queue
            new CustomThreadFactory(),      // thread factory
            new ThreadPoolExecutor.CallerRunsPolicy() // rejection policy
        );
        
        try {
            // Submit tasks
            for (int i = 0; i < 20; i++) {
                final int taskId = i;
                customPool.submit(() -> {
                    System.out.println("Custom pool task " + taskId + 
                        " by " + Thread.currentThread().getName());
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
            
            // Monitor pool status
            monitorThreadPool(customPool);
            
        } finally {
            customPool.shutdown();
        }
    }
    
    private void monitorThreadPool(ThreadPoolExecutor pool) {
        new Thread(() -> {
            while (!pool.isTerminated()) {
                System.out.printf("Pool Status - Active: %d, Pool Size: %d, Queue Size: %d%n",
                    pool.getActiveCount(),
                    pool.getPoolSize(),
                    pool.getQueue().size());
                
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "Monitor").start();
    }
    
    // Custom thread factory
    static class CustomThreadFactory implements ThreadFactory {
        private int threadCount = 0;
        
        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, "CustomWorker-" + (++threadCount));
            thread.setDaemon(false);
            thread.setPriority(Thread.NORM_PRIORITY);
            return thread;
        }
    }
}
```

## Callable and Future

Callable is like Runnable but can return a result and throw exceptions. Future represents the result of an asynchronous computation.

### Basic Callable and Future

```java
import java.util.concurrent.*;
import java.util.List;
import java.util.ArrayList;

public class CallableFutureExample {
    
    public void demonstrateCallableAndFuture() throws InterruptedException, ExecutionException {
        ExecutorService executor = Executors.newFixedThreadPool(3);
        
        try {
            // Single Callable task
            Callable<Integer> task = () -> {
                Thread.sleep(2000);
                return 42;
            };
            
            Future<Integer> future = executor.submit(task);
            
            // Do other work while task executes
            System.out.println("Task submitted, doing other work...");
            
            // Get result (blocks until complete)
            Integer result = future.get();
            System.out.println("Task result: " + result);
            
            // Multiple Callable tasks
            List<Callable<String>> tasks = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                final int taskId = i;
                tasks.add(() -> {
                    Thread.sleep(1000 + (taskId * 500));
                    return "Task " + taskId + " result";
                });
            }
            
            // Execute all tasks and get results
            List<Future<String>> futures = executor.invokeAll(tasks);
            
            for (int i = 0; i < futures.size(); i++) {
                String taskResult = futures.get(i).get();
                System.out.println("Result " + i + ": " + taskResult);
            }
            
            // Execute any task (first to complete)
            String firstResult = executor.invokeAny(tasks);
            System.out.println("First completed result: " + firstResult);
            
        } finally {
            executor.shutdown();
        }
    }
    
    // Future with timeout and cancellation
    public void demonstrateFutureFeatures() throws InterruptedException {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        
        try {
            Future<String> future = executor.submit(() -> {
                try {
                    Thread.sleep(5000); // Long-running task
                    return "Completed";
                } catch (InterruptedException e) {
                    return "Interrupted";
                }
            });
            
            try {
                // Wait maximum 2 seconds
                String result = future.get(2, TimeUnit.SECONDS);
                System.out.println("Result: " + result);
            } catch (TimeoutException e) {
                System.out.println("Task timed out, cancelling...");
                boolean cancelled = future.cancel(true); // Interrupt if running
                System.out.println("Cancelled: " + cancelled);
            } catch (ExecutionException e) {
                System.out.println("Task failed: " + e.getCause());
            }
            
        } finally {
            executor.shutdown();
        }
    }
}
```

### Custom Callable Examples

```java
import java.util.concurrent.*;
import java.util.Random;

public class CustomCallableExamples {
    
    // File processing callable
    static class FileProcessor implements Callable<ProcessingResult> {
        private final String filename;
        
        public FileProcessor(String filename) {
            this.filename = filename;
        }
        
        @Override
        public ProcessingResult call() throws Exception {
            // Simulate file processing
            Thread.sleep(new Random().nextInt(3000));
            
            if (filename.contains("error")) {
                throw new RuntimeException("Processing failed for " + filename);
            }
            
            return new ProcessingResult(filename, "Processed successfully");
        }
    }
    
    // Mathematical calculation callable
    static class FactorialCalculator implements Callable<Long> {
        private final int number;
        
        public FactorialCalculator(int number) {
            this.number = number;
        }
        
        @Override
        public Long call() throws Exception {
            if (number < 0) {
                throw new IllegalArgumentException("Number must be non-negative");
            }
            
            long result = 1;
            for (int i = 1; i <= number; i++) {
                result *= i;
                Thread.sleep(10); // Simulate computation time
            }
            return result;
        }
    }
    
    public void runExamples() {
        ExecutorService executor = Executors.newFixedThreadPool(4);
        
        try {
            // File processing example
            String[] files = {"file1.txt", "file2.txt", "error_file.txt", "file3.txt"};
            List<Future<ProcessingResult>> fileResults = new ArrayList<>();
            
            for (String file : files) {
                Future<ProcessingResult> future = executor.submit(new FileProcessor(file));
                fileResults.add(future);
            }
            
            // Collect results
            for (Future<ProcessingResult> future : fileResults) {
                try {
                    ProcessingResult result = future.get();
                    System.out.println("File processing: " + result);
                } catch (ExecutionException e) {
                    System.out.println("File processing failed: " + e.getCause().getMessage());
                }
            }
            
            // Factorial calculation example
            List<Future<Long>> factorialResults = new ArrayList<>();
            for (int i = 1; i <= 10; i++) {
                Future<Long> future = executor.submit(new FactorialCalculator(i));
                factorialResults.add(future);
            }
            
            for (int i = 0; i < factorialResults.size(); i++) {
                try {
                    Long result = factorialResults.get(i).get();
                    System.out.println((i + 1) + "! = " + result);
                } catch (ExecutionException e) {
                    System.out.println("Calculation failed: " + e.getCause().getMessage());
                }
            }
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            executor.shutdown();
        }
    }
    
    static class ProcessingResult {
        private final String filename;
        private final String message;
        
        public ProcessingResult(String filename, String message) {
            this.filename = filename;
            this.message = message;
        }
        
        @Override
        public String toString() {
            return filename + ": " + message;
        }
    }
}
```

## CompletableFuture

CompletableFuture provides a more powerful and flexible way to handle asynchronous programming.

### Basic CompletableFuture Usage

```java
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class CompletableFutureBasics {
    
    public void basicUsage() throws ExecutionException, InterruptedException {
        // Create completed future
        CompletableFuture<String> completedFuture = CompletableFuture.completedFuture("Hello");
        System.out.println("Completed future: " + completedFuture.get());
        
        // Asynchronous computation
        CompletableFuture<String> asyncFuture = CompletableFuture.supplyAsync(() -> {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return "Async result";
        });
        
        System.out.println("Async future: " + asyncFuture.get());
        
        // Asynchronous action (no return value)
        CompletableFuture<Void> actionFuture = CompletableFuture.runAsync(() -> {
            System.out.println("Running async action in: " + Thread.currentThread().getName());
        });
        
        actionFuture.get(); // Wait for completion
    }
    
    public void chainingOperations() {
        CompletableFuture<String> future = CompletableFuture
            .supplyAsync(() -> {
                System.out.println("Initial computation");
                return "Hello";
            })
            .thenApply(result -> {
                System.out.println("Transforming: " + result);
                return result + " World";
            })
            .thenApply(result -> {
                System.out.println("Final transformation: " + result);
                return result.toUpperCase();
            });
        
        future.thenAccept(result -> {
            System.out.println("Final result: " + result);
        });
        
        // Wait for completion
        future.join();
    }
    
    public void errorHandling() {
        CompletableFuture<String> future = CompletableFuture
            .supplyAsync(() -> {
                if (Math.random() > 0.5) {
                    throw new RuntimeException("Random failure");
                }
                return "Success";
            })
            .exceptionally(throwable -> {
                System.out.println("Error occurred: " + throwable.getMessage());
                return "Default value";
            })
            .thenApply(result -> {
                return "Processed: " + result;
            });
        
        future.thenAccept(System.out::println);
        future.join();
    }
}
```

### Advanced CompletableFuture Patterns

```java
import java.util.concurrent.CompletableFuture;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Arrays;

public class AdvancedCompletableFuture {
    
    public void combiningFutures() {
        CompletableFuture<String> future1 = CompletableFuture.supplyAsync(() -> {
            sleep(1000);
            return "Hello";
        });
        
        CompletableFuture<String> future2 = CompletableFuture.supplyAsync(() -> {
            sleep(1500);
            return "World";
        });
        
        // Combine two futures
        CompletableFuture<String> combined = future1.thenCombine(future2, (s1, s2) -> {
            return s1 + " " + s2;
        });
        
        combined.thenAccept(result -> {
            System.out.println("Combined result: " + result);
        });
        
        // Wait for either future to complete
        CompletableFuture<String> either = future1.applyToEither(future2, result -> {
            return "First completed: " + result;
        });
        
        either.thenAccept(System.out::println);
        
        // Wait for all to complete
        CompletableFuture.allOf(future1, future2, combined, either).join();
    }
    
    public void asyncChaining() {
        CompletableFuture<String> future = CompletableFuture
            .supplyAsync(() -> {
                System.out.println("Step 1 in: " + Thread.currentThread().getName());
                return "data";
            })
            .thenComposeAsync(data -> {
                System.out.println("Step 2 in: " + Thread.currentThread().getName());
                return CompletableFuture.supplyAsync(() -> {
                    sleep(1000);
                    return data.toUpperCase();
                });
            })
            .thenApplyAsync(data -> {
                System.out.println("Step 3 in: " + Thread.currentThread().getName());
                return "Processed: " + data;
            });
        
        future.thenAccept(result -> {
            System.out.println("Final: " + result + " in: " + Thread.currentThread().getName());
        });
        
        future.join();
    }
    
    public void parallelProcessing() {
        List<String> urls = Arrays.asList(
            "http://example1.com",
            "http://example2.com",
            "http://example3.com",
            "http://example4.com"
        );
        
        // Process URLs in parallel
        List<CompletableFuture<String>> futures = urls.stream()
            .map(url -> CompletableFuture.supplyAsync(() -> fetchData(url)))
            .collect(Collectors.toList());
        
        // Combine all results
        CompletableFuture<List<String>> allResults = CompletableFuture.allOf(
            futures.toArray(new CompletableFuture[0])
        ).thenApply(v -> 
            futures.stream()
                .map(CompletableFuture::join)
                .collect(Collectors.toList())
        );
        
        allResults.thenAccept(results -> {
            System.out.println("All results: " + results);
        });
        
        allResults.join();
    }
    
    private String fetchData(String url) {
        sleep(1000 + (int)(Math.random() * 2000));
        return "Data from " + url;
    }
    
    private void sleep(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

## Fork/Join Framework

The Fork/Join framework is designed for parallel processing of recursive tasks.

### Basic Fork/Join Example

```java
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

public class ForkJoinExample {
    
    // Recursive task for computing sum of array
    static class SumTask extends RecursiveTask<Long> {
        private static final int THRESHOLD = 1000;
        private final int[] array;
        private final int start;
        private final int end;
        
        public SumTask(int[] array, int start, int end) {
            this.array = array;
            this.start = start;
            this.end = end;
        }
        
        @Override
        protected Long compute() {
            int length = end - start;
            
            if (length <= THRESHOLD) {
                // Base case: compute directly
                long sum = 0;
                for (int i = start; i < end; i++) {
                    sum += array[i];
                }
                return sum;
            } else {
                // Recursive case: split task
                int mid = start + length / 2;
                
                SumTask leftTask = new SumTask(array, start, mid);
                SumTask rightTask = new SumTask(array, mid, end);
                
                // Fork left task (execute asynchronously)
                leftTask.fork();
                
                // Compute right task in current thread
                Long rightResult = rightTask.compute();
                
                // Join left task result
                Long leftResult = leftTask.join();
                
                return leftResult + rightResult;
            }
        }
    }
    
    public void demonstrateForkJoin() {
        // Create large array
        int[] array = new int[10_000_000];
        for (int i = 0; i < array.length; i++) {
            array[i] = i + 1;
        }
        
        // Create ForkJoinPool
        ForkJoinPool pool = new ForkJoinPool();
        
        try {
            // Sequential computation
            long start = System.currentTimeMillis();
            long sequentialSum = 0;
            for (int value : array) {
                sequentialSum += value;
            }
            long sequentialTime = System.currentTimeMillis() - start;
            
            // Parallel computation using Fork/Join
            start = System.currentTimeMillis();
            SumTask task = new SumTask(array, 0, array.length);
            Long parallelSum = pool.invoke(task);
            long parallelTime = System.currentTimeMillis() - start;
            
            System.out.println("Sequential sum: " + sequentialSum + " (Time: " + sequentialTime + "ms)");
            System.out.println("Parallel sum: " + parallelSum + " (Time: " + parallelTime + "ms)");
            System.out.println("Speedup: " + (double)sequentialTime / parallelTime);
            
        } finally {
            pool.shutdown();
        }
    }
}
```

### Parallel Merge Sort with Fork/Join

```java
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.Arrays;

public class ParallelMergeSort {
    
    static class MergeSortTask extends RecursiveAction {
        private static final int THRESHOLD = 1000;
        private final int[] array;
        private final int start;
        private final int end;
        private final int[] temp;
        
        public MergeSortTask(int[] array, int start, int end, int[] temp) {
            this.array = array;
            this.start = start;
            this.end = end;
            this.temp = temp;
        }
        
        @Override
        protected void compute() {
            if (end - start <= THRESHOLD) {
                // Base case: use sequential sort
                Arrays.sort(array, start, end);
            } else {
                // Recursive case: split and merge
                int mid = start + (end - start) / 2;
                
                MergeSortTask leftTask = new MergeSortTask(array, start, mid, temp);
                MergeSortTask rightTask = new MergeSortTask(array, mid, end, temp);
                
                // Execute both tasks in parallel
                invokeAll(leftTask, rightTask);
                
                // Merge the sorted halves
                merge(array, start, mid, end, temp);
            }
        }
        
        private void merge(int[] array, int start, int mid, int end, int[] temp) {
            // Copy to temporary array
            System.arraycopy(array, start, temp, start, end - start);
            
            int i = start, j = mid, k = start;
            
            // Merge back to original array
            while (i < mid && j < end) {
                if (temp[i] <= temp[j]) {
                    array[k++] = temp[i++];
                } else {
                    array[k++] = temp[j++];
                }
            }
            
            // Copy remaining elements
            while (i < mid) {
                array[k++] = temp[i++];
            }
            while (j < end) {
                array[k++] = temp[j++];
            }
        }
    }
    
    public void demonstrateParallelMergeSort() {
        // Create random array
        int[] array = new int[1_000_000];
        for (int i = 0; i < array.length; i++) {
            array[i] = (int) (Math.random() * 1000);
        }
        
        int[] sequentialArray = array.clone();
        int[] parallelArray = array.clone();
        
        // Sequential sort
        long start = System.currentTimeMillis();
        Arrays.sort(sequentialArray);
        long sequentialTime = System.currentTimeMillis() - start;
        
        // Parallel sort
        ForkJoinPool pool = new ForkJoinPool();
        try {
            start = System.currentTimeMillis();
            int[] temp = new int[parallelArray.length];
            MergeSortTask task = new MergeSortTask(parallelArray, 0, parallelArray.length, temp);
            pool.invoke(task);
            long parallelTime = System.currentTimeMillis() - start;
            
            System.out.println("Sequential sort time: " + sequentialTime + "ms");
            System.out.println("Parallel sort time: " + parallelTime + "ms");
            System.out.println("Speedup: " + (double)sequentialTime / parallelTime);
            
            // Verify correctness
            boolean correct = Arrays.equals(sequentialArray, parallelArray);
            System.out.println("Results match: " + correct);
            
        } finally {
            pool.shutdown();
        }
    }
}
```

## Summary

Advanced threading concepts provide powerful tools for concurrent programming:

- **Thread Pools**: Efficient thread management and reuse
- **Callable/Future**: Asynchronous computations with results
- **CompletableFuture**: Modern asynchronous programming with composition
- **Fork/Join**: Parallel processing of recursive tasks
- **Concurrent Collections**: Thread-safe data structures
- **Atomic Classes**: Lock-free thread-safe operations
- **ThreadLocal**: Thread-specific data storage

These concepts enable building scalable, efficient, and maintainable concurrent applications.

Next: [Concurrent Collections and Atomic Classes](05-Concurrent-Collections-Atomic.md)