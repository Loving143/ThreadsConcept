# Java Threading Concepts - Complete Guide

This repository demonstrates fundamental threading concepts in Java, including thread creation, execution, memory management, and synchronization.

## Files Overview

### 1. ThreadBasics.java
- **Thread Creation Methods**: Shows 3 ways to create threads
  - Extending Thread class
  - Implementing Runnable interface  
  - Using lambda expressions
- **Simultaneous Execution**: Demonstrates how multiple threads run concurrently
- **Thread Management**: Shows start(), join(), and thread naming

### 2. ThreadMemoryDemo.java
- **Memory Model**: Demonstrates stack vs heap memory usage
- **Shared vs Local Data**: Shows how threads share heap but have separate stacks
- **Synchronization**: Basic synchronized block usage

### 3. ThreadLifecycleDemo.java
- **Thread States**: NEW, RUNNABLE, WAITING, TIMED_WAITING, TERMINATED
- **State Transitions**: How threads move between states
- **Thread Interruption**: Graceful thread termination

### 4. ThreadSynchronizationDemo.java
- **Race Conditions**: Problems with unsynchronized access
- **Synchronization Solutions**: Using synchronized methods
- **Producer-Consumer Pattern**: Advanced synchronization with wait/notify

## How Threads Work at JVM Level

### Thread Creation Process
1. **JVM Thread Creation**: When you call `thread.start()`, JVM creates a native OS thread
2. **Stack Allocation**: Each thread gets its own stack memory (typically 1MB)
3. **Program Counter**: Each thread has its own program counter register
4. **Thread Scheduling**: JVM scheduler decides when threads run

### Memory Model
```
┌─────────────────────────────────────────────────────────────┐
│                        JVM Memory                           │
├─────────────────────────────────────────────────────────────┤
│  Heap Memory (Shared by all threads)                       │
│  ├── Objects, Arrays, Instance Variables                   │
│  ├── Garbage Collection occurs here                        │
│  └── Synchronized access needed for thread safety          │
├─────────────────────────────────────────────────────────────┤
│  Method Area (Shared by all threads)                       │
│  ├── Class definitions, Static variables                   │
│  ├── Runtime constant pool                                 │
│  └── Method bytecode                                       │
├─────────────────────────────────────────────────────────────┤
│  Thread 1 Stack    │  Thread 2 Stack    │  Thread N Stack  │
│  ├── Local vars    │  ├── Local vars    │  ├── Local vars  │
│  ├── Method calls  │  ├── Method calls  │  ├── Method calls│
│  ├── Partial       │  ├── Partial       │  ├── Partial     │
│  │   results       │  │   results       │  │   results     │
│  └── Thread-safe   │  └── Thread-safe   │  └── Thread-safe │
└─────────────────────────────────────────────────────────────┘
```

### Thread Execution
1. **Time Slicing**: OS gives each thread small time slices to execute
2. **Context Switching**: CPU saves/restores thread state when switching
3. **Preemptive Scheduling**: Higher priority threads can interrupt lower priority ones

## Running the Examples

Compile and run each file to see different threading concepts:

```bash
# Compile all files
javac *.java

# Run basic threading demo
java ThreadBasics

# Run memory demonstration
java ThreadMemoryDemo

# Run lifecycle demo
java ThreadLifecycleDemo

# Run synchronization demo
java ThreadSynchronizationDemo
```

## Key Threading Concepts Explained

### 1. Thread vs Process
- **Process**: Independent program with its own memory space
- **Thread**: Lightweight unit within a process, shares memory

### 2. Concurrency vs Parallelism
- **Concurrency**: Multiple threads making progress (may not be simultaneous)
- **Parallelism**: Multiple threads executing simultaneously on multiple cores

### 3. Thread Safety Issues
- **Race Conditions**: Multiple threads accessing shared data simultaneously
- **Data Corruption**: Inconsistent state due to unsynchronized access
- **Deadlocks**: Threads waiting for each other indefinitely

### 4. Synchronization Mechanisms
- **synchronized keyword**: Mutual exclusion locks
- **wait/notify**: Thread communication
- **volatile**: Ensures visibility of changes across threads
- **Lock classes**: More flexible locking mechanisms

## Best Practices

1. **Prefer Runnable over Thread**: More flexible, allows multiple inheritance
2. **Use thread pools**: Avoid creating threads manually for production code
3. **Handle InterruptedException**: Always restore interrupt status
4. **Minimize shared state**: Reduce synchronization needs
5. **Use concurrent collections**: Thread-safe alternatives to regular collections

## Advanced Topics to Explore

- Thread pools (ExecutorService)
- Concurrent collections (ConcurrentHashMap, BlockingQueue)
- Atomic classes (AtomicInteger, AtomicReference)
- Lock-free programming
- Fork/Join framework
- CompletableFuture for asynchronous programming