# Threading Fundamentals

## Table of Contents
1. [What is a Thread?](#what-is-a-thread)
2. [Process vs Thread](#process-vs-thread)
3. [Why Use Threads?](#why-use-threads)
4. [Thread Creation in Java](#thread-creation-in-java)
5. [Thread Lifecycle](#thread-lifecycle)
6. [Basic Thread Operations](#basic-thread-operations)

## What is a Thread?

A **thread** is the smallest unit of execution within a process. Think of it as a lightweight sub-process that can run concurrently with other threads within the same program.

### Key Characteristics:
- **Lightweight**: Threads share memory space, making them faster to create than processes
- **Concurrent**: Multiple threads can execute simultaneously
- **Shared Resources**: Threads within a process share heap memory, file handles, and other resources
- **Independent Execution**: Each thread has its own program counter and stack

## Process vs Thread

| Aspect | Process | Thread |
|--------|---------|--------|
| **Memory** | Separate memory space | Shared memory space |
| **Creation Cost** | High (OS overhead) | Low (minimal overhead) |
| **Communication** | IPC (pipes, sockets) | Shared memory |
| **Isolation** | Fully isolated | Share resources |
| **Crash Impact** | Isolated crashes | Can affect entire process |

```java
// Example: Single-threaded vs Multi-threaded execution
public class ProcessVsThread {
    public static void main(String[] args) {
        System.out.println("Main process ID: " + ProcessHandle.current().pid());
        System.out.println("Main thread ID: " + Thread.currentThread().getId());
        
        // Creating a new thread within the same process
        Thread newThread = new Thread(() -> {
            System.out.println("New thread ID: " + Thread.currentThread().getId());
            System.out.println("Same process ID: " + ProcessHandle.current().pid());
        });
        
        newThread.start();
    }
}
```

## Why Use Threads?

### 1. **Improved Performance**
- **Parallelism**: Utilize multiple CPU cores
- **Concurrency**: Overlap I/O operations with computation

### 2. **Better User Experience**
- **Responsiveness**: UI remains responsive during background tasks
- **Multitasking**: Handle multiple operations simultaneously

### 3. **Resource Efficiency**
- **Shared Memory**: Lower memory overhead than processes
- **Context Switching**: Faster than process switching

### 4. **Scalability**
- **Server Applications**: Handle multiple client requests
- **Producer-Consumer**: Separate data generation from processing

## Thread Creation in Java

Java provides several ways to create and use threads:

### Method 1: Extending Thread Class

```java
class MyThread extends Thread {
    private String threadName;
    
    public MyThread(String name) {
        this.threadName = name;
        setName(name); // Set thread name
    }
    
    @Override
    public void run() {
        for (int i = 1; i <= 5; i++) {
            System.out.println(threadName + " executing step " + i);
            try {
                Thread.sleep(1000); // Pause for 1 second
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}

// Usage
MyThread thread1 = new MyThread("Worker-1");
thread1.start(); // Don't call run() directly!
```

### Method 2: Implementing Runnable Interface (Preferred)

```java
class MyTask implements Runnable {
    private String taskName;
    
    public MyTask(String name) {
        this.taskName = name;
    }
    
    @Override
    public void run() {
        for (int i = 1; i <= 5; i++) {
            System.out.println(taskName + " processing item " + i);
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}

// Usage
Thread thread2 = new Thread(new MyTask("Task-1"), "Task-Thread");
thread2.start();
```

### Method 3: Lambda Expressions (Java 8+)

```java
// Inline lambda
Thread thread3 = new Thread(() -> {
    for (int i = 1; i <= 5; i++) {
        System.out.println("Lambda thread step " + i);
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
    }
}, "Lambda-Thread");

thread3.start();
```

### Method 4: Anonymous Inner Class

```java
Thread thread4 = new Thread(new Runnable() {
    @Override
    public void run() {
        System.out.println("Anonymous thread executing");
    }
}, "Anonymous-Thread");

thread4.start();
```

## Thread Lifecycle

Threads go through several states during their lifetime:

### Thread States

1. **NEW**: Thread created but not started
2. **RUNNABLE**: Thread executing or ready to execute
3. **BLOCKED**: Thread blocked waiting for monitor lock
4. **WAITING**: Thread waiting indefinitely for another thread
5. **TIMED_WAITING**: Thread waiting for specified time
6. **TERMINATED**: Thread completed execution

```java
public class ThreadStatesDemo {
    public static void main(String[] args) throws InterruptedException {
        Thread worker = new Thread(() -> {
            try {
                Thread.sleep(2000); // TIMED_WAITING
                synchronized (ThreadStatesDemo.class) {
                    ThreadStatesDemo.class.wait(1000); // WAITING
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "StateDemo");
        
        System.out.println("1. NEW: " + worker.getState());
        
        worker.start();
        System.out.println("2. RUNNABLE: " + worker.getState());
        
        Thread.sleep(500);
        System.out.println("3. TIMED_WAITING: " + worker.getState());
        
        worker.join(); // Wait for completion
        System.out.println("4. TERMINATED: " + worker.getState());
    }
}
```

### State Transition Diagram

```
NEW → start() → RUNNABLE ⟷ BLOCKED
                    ↓
              WAITING/TIMED_WAITING
                    ↓
               TERMINATED
```

## Basic Thread Operations

### 1. Starting Threads

```java
Thread thread = new Thread(task);
thread.start(); // Creates new thread and calls run()

// NEVER do this:
// thread.run(); // Executes in current thread, not new thread!
```

### 2. Thread Naming

```java
Thread thread = new Thread(task, "MyThread");
// or
thread.setName("MyThread");
String name = thread.getName();
```

### 3. Thread Priority

```java
thread.setPriority(Thread.MAX_PRIORITY); // 10
thread.setPriority(Thread.NORM_PRIORITY); // 5 (default)
thread.setPriority(Thread.MIN_PRIORITY); // 1
```

### 4. Thread Sleep

```java
try {
    Thread.sleep(1000); // Sleep for 1 second
} catch (InterruptedException e) {
    Thread.currentThread().interrupt(); // Restore interrupt status
}
```

### 5. Thread Join

```java
Thread worker = new Thread(task);
worker.start();

try {
    worker.join(); // Wait for worker to complete
    // or
    worker.join(5000); // Wait maximum 5 seconds
} catch (InterruptedException e) {
    Thread.currentThread().interrupt();
}
```

### 6. Thread Interruption

```java
// Interrupt a thread
thread.interrupt();

// Check if interrupted
if (Thread.currentThread().isInterrupted()) {
    // Handle interruption
    return;
}

// In blocking operations
try {
    Thread.sleep(1000);
} catch (InterruptedException e) {
    Thread.currentThread().interrupt(); // Restore status
    return; // Exit gracefully
}
```

## Best Practices for Basic Threading

1. **Prefer Runnable over Thread**: More flexible, allows multiple inheritance
2. **Always handle InterruptedException**: Restore interrupt status
3. **Use meaningful thread names**: Helps with debugging
4. **Don't call run() directly**: Always use start()
5. **Check for interruption**: In long-running loops
6. **Clean resource usage**: Close resources in finally blocks

## Common Mistakes

1. **Calling run() instead of start()**
   ```java
   // Wrong
   thread.run(); // Executes in current thread
   
   // Correct
   thread.start(); // Creates new thread
   ```

2. **Ignoring InterruptedException**
   ```java
   // Wrong
   try {
       Thread.sleep(1000);
   } catch (InterruptedException e) {
       // Ignoring exception
   }
   
   // Correct
   try {
       Thread.sleep(1000);
   } catch (InterruptedException e) {
       Thread.currentThread().interrupt();
       return;
   }
   ```

3. **Starting thread multiple times**
   ```java
   Thread thread = new Thread(task);
   thread.start();
   thread.start(); // IllegalThreadStateException!
   ```

## Summary

Threading fundamentals provide the foundation for concurrent programming in Java. Understanding thread creation, lifecycle, and basic operations is crucial before moving to advanced concepts like synchronization and thread pools.

**Key Takeaways:**
- Threads enable concurrent execution within a single process
- Use Runnable interface for better design flexibility
- Always handle thread interruption properly
- Understand thread states and transitions
- Follow best practices to avoid common pitfalls

Next: [Memory Model and Thread Safety](02-Memory-Model-Thread-Safety.md)