# Real-World Examples and Case Studies

## Table of Contents
1. [Web Server Request Processing](#web-server-request-processing)
2. [Producer-Consumer Data Pipeline](#producer-consumer-data-pipeline)
3. [Parallel File Processing](#parallel-file-processing)
4. [Cache Implementation](#cache-implementation)
5. [Database Connection Pool](#database-connection-pool)
6. [Event-Driven System](#event-driven-system)
7. [Batch Processing System](#batch-processing-system)
8. [Real-Time Data Processing](#real-time-data-processing)

## Web Server Request Processing

A realistic web server that handles multiple client requests concurrently.

```java
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class ConcurrentWebServer {
    private final int port;
    private final ExecutorService threadPool;
    private final AtomicLong requestCounter = new AtomicLong(0);
    private volatile boolean running = false;
    
    public ConcurrentWebServer(int port, int maxThreads) {
        this.port = port;
        this.threadPool = Executors.newFixedThreadPool(maxThreads);
    }
    
    public void start() throws IOException {
        ServerSocket serverSocket = new ServerSocket(port);
        running = true;
        
        System.out.println("Web server started on port " + port);
        
        // Accept connections in main thread
        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                
                // Handle each request in thread pool
                threadPool.submit(new RequestHandler(clientSocket, requestCounter.incrementAndGet()));
                
            } catch (IOException e) {
                if (running) {
                    System.err.println("Error accepting connection: " + e.getMessage());
                }
            }
        }
        
        serverSocket.close();
        threadPool.shutdown();
    }
    
    public void stop() {
        running = false;
    }
    
    // Handles individual HTTP requests
    static class RequestHandler implements Runnable {
        private final Socket clientSocket;
        private final long requestId;
        
        public RequestHandler(Socket clientSocket, long requestId) {
            this.clientSocket = clientSocket;
            this.requestId = requestId;
        }
        
        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                 PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)) {
                
                System.out.println("Handling request " + requestId + " in thread " + 
                    Thread.currentThread().getName());
                
                // Read HTTP request
                String requestLine = in.readLine();
                if (requestLine != null) {
                    String[] parts = requestLine.split(" ");
                    if (parts.length >= 2) {
                        String method = parts[0];
                        String path = parts[1];
                        
                        // Process request based on path
                        handleRequest(method, path, out);
                    }
                }
                
            } catch (IOException e) {
                System.err.println("Error handling request " + requestId + ": " + e.getMessage());
            } finally {
                try {
                    clientSocket.close();
                } catch (IOException e) {
                    System.err.println("Error closing client socket: " + e.getMessage());
                }
            }
        }
        
        private void handleRequest(String method, String path, PrintWriter out) {
            // Simulate processing time
            try {
                Thread.sleep(100 + (int)(Math.random() * 200));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            
            // Generate HTTP response
            out.println("HTTP/1.1 200 OK");
            out.println("Content-Type: text/html");
            out.println("Connection: close");
            out.println();
            out.println("<html><body>");
            out.println("<h1>Hello from Concurrent Web Server!</h1>");
            out.println("<p>Request ID: " + requestId + "</p>");
            out.println("<p>Method: " + method + "</p>");
            out.println("<p>Path: " + path + "</p>");
            out.println("<p>Thread: " + Thread.currentThread().getName() + "</p>");
            out.println("<p>Time: " + new java.util.Date() + "</p>");
            out.println("</body></html>");
        }
    }
    
    // Load testing client
    public static class LoadTestClient {
        public static void testServer(String host, int port, int numRequests, int concurrency) {
            ExecutorService executor = Executors.newFixedThreadPool(concurrency);
            CountDownLatch latch = new CountDownLatch(numRequests);
            AtomicLong successCount = new AtomicLong(0);
            AtomicLong errorCount = new AtomicLong(0);
            
            long startTime = System.currentTimeMillis();
            
            for (int i = 0; i < numRequests; i++) {
                executor.submit(() -> {
                    try (Socket socket = new Socket(host, port);
                         PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                         BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                        
                        // Send HTTP request
                        out.println("GET /test HTTP/1.1");
                        out.println("Host: " + host);
                        out.println("Connection: close");
                        out.println();
                        
                        // Read response
                        String line;
                        while ((line = in.readLine()) != null) {
                            // Process response
                        }
                        
                        successCount.incrementAndGet();
                        
                    } catch (IOException e) {
                        errorCount.incrementAndGet();
                        System.err.println("Request failed: " + e.getMessage());
                    } finally {
                        latch.countDown();
                    }
                });
            }
            
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            
            long endTime = System.currentTimeMillis();
            long totalTime = endTime - startTime;
            
            System.out.println("Load test completed:");
            System.out.println("Total requests: " + numRequests);
            System.out.println("Successful: " + successCount.get());
            System.out.println("Failed: " + errorCount.get());
            System.out.println("Total time: " + totalTime + "ms");
            System.out.println("Requests per second: " + (numRequests * 1000.0 / totalTime));
            
            executor.shutdown();
        }
    }
    
    public static void main(String[] args) throws IOException {
        ConcurrentWebServer server = new ConcurrentWebServer(8080, 10);
        
        // Start server in separate thread
        Thread serverThread = new Thread(() -> {
            try {
                server.start();
            } catch (IOException e) {
                System.err.println("Server error: " + e.getMessage());
            }
        });
        
        serverThread.start();
        
        // Wait a bit for server to start
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // Run load test
        LoadTestClient.testServer("localhost", 8080, 100, 10);
        
        // Stop server
        server.stop();
    }
}
```

## Producer-Consumer Data Pipeline

A data processing pipeline with multiple stages and buffering.

```java
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

public class DataProcessingPipeline<T, R> {
    private final BlockingQueue<T> inputQueue;
    private final BlockingQueue<R> outputQueue;
    private final ExecutorService producerPool;
    private final ExecutorService processorPool;
    private final ExecutorService consumerPool;
    private final AtomicLong processedCount = new AtomicLong(0);
    private volatile boolean shutdown = false;
    
    public DataProcessingPipeline(int queueSize, int numProducers, int numProcessors, int numConsumers) {
        this.inputQueue = new LinkedBlockingQueue<>(queueSize);
        this.outputQueue = new LinkedBlockingQueue<>(queueSize);
        this.producerPool = Executors.newFixedThreadPool(numProducers);
        this.processorPool = Executors.newFixedThreadPool(numProcessors);
        this.consumerPool = Executors.newFixedThreadPool(numConsumers);
    }
    
    public void start(DataProducer<T> producer, 
                     Function<T, R> processor, 
                     DataConsumer<R> consumer) {
        
        // Start producers
        for (int i = 0; i < ((ThreadPoolExecutor)producerPool).getCorePoolSize(); i++) {
            producerPool.submit(new ProducerTask<>(producer, inputQueue));
        }
        
        // Start processors
        for (int i = 0; i < ((ThreadPoolExecutor)processorPool).getCorePoolSize(); i++) {
            processorPool.submit(new ProcessorTask<>(inputQueue, outputQueue, processor, processedCount));
        }
        
        // Start consumers
        for (int i = 0; i < ((ThreadPoolExecutor)consumerPool).getCorePoolSize(); i++) {
            consumerPool.submit(new ConsumerTask<>(outputQueue, consumer));
        }
        
        // Monitor pipeline
        startMonitoring();
    }
    
    public void shutdown() throws InterruptedException {
        shutdown = true;
        
        producerPool.shutdown();
        processorPool.shutdown();
        consumerPool.shutdown();
        
        producerPool.awaitTermination(30, TimeUnit.SECONDS);
        processorPool.awaitTermination(30, TimeUnit.SECONDS);
        consumerPool.awaitTermination(30, TimeUnit.SECONDS);
    }
    
    private void startMonitoring() {
        Thread monitor = new Thread(() -> {
            while (!shutdown) {
                try {
                    Thread.sleep(5000);
                    System.out.printf("Pipeline Status - Input Queue: %d, Output Queue: %d, Processed: %d%n",
                        inputQueue.size(), outputQueue.size(), processedCount.get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "Pipeline-Monitor");
        
        monitor.setDaemon(true);
        monitor.start();
    }
    
    // Producer task
    static class ProducerTask<T> implements Runnable {
        private final DataProducer<T> producer;
        private final BlockingQueue<T> queue;
        
        public ProducerTask(DataProducer<T> producer, BlockingQueue<T> queue) {
            this.producer = producer;
            this.queue = queue;
        }
        
        @Override
        public void run() {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    T data = producer.produce();
                    if (data == null) {
                        break; // No more data
                    }
                    queue.put(data);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
    
    // Processor task
    static class ProcessorTask<T, R> implements Runnable {
        private final BlockingQueue<T> inputQueue;
        private final BlockingQueue<R> outputQueue;
        private final Function<T, R> processor;
        private final AtomicLong processedCount;
        
        public ProcessorTask(BlockingQueue<T> inputQueue, BlockingQueue<R> outputQueue,
                           Function<T, R> processor, AtomicLong processedCount) {
            this.inputQueue = inputQueue;
            this.outputQueue = outputQueue;
            this.processor = processor;
            this.processedCount = processedCount;
        }
        
        @Override
        public void run() {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    T input = inputQueue.take();
                    R output = processor.apply(input);
                    outputQueue.put(output);
                    processedCount.incrementAndGet();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
    
    // Consumer task
    static class ConsumerTask<R> implements Runnable {
        private final BlockingQueue<R> queue;
        private final DataConsumer<R> consumer;
        
        public ConsumerTask(BlockingQueue<R> queue, DataConsumer<R> consumer) {
            this.queue = queue;
            this.consumer = consumer;
        }
        
        @Override
        public void run() {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    R data = queue.take();
                    consumer.consume(data);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
    
    // Interfaces for pipeline components
    interface DataProducer<T> {
        T produce() throws InterruptedException;
    }
    
    interface DataConsumer<T> {
        void consume(T data);
    }
    
    // Example usage
    public static void main(String[] args) throws InterruptedException {
        DataProcessingPipeline<String, String> pipeline = 
            new DataProcessingPipeline<>(100, 2, 4, 2);
        
        // Sample producer
        DataProducer<String> producer = new DataProducer<String>() {
            private int count = 0;
            
            @Override
            public String produce() throws InterruptedException {
                if (count >= 1000) return null; // Stop producing
                Thread.sleep(10); // Simulate data generation time
                return "Data-" + (++count);
            }
        };
        
        // Sample processor
        Function<String, String> processor = data -> {
            try {
                Thread.sleep(50); // Simulate processing time
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return data.toUpperCase() + "-PROCESSED";
        };
        
        // Sample consumer
        DataConsumer<String> consumer = data -> {
            System.out.println("Consumed: " + data + " by " + Thread.currentThread().getName());
            try {
                Thread.sleep(20); // Simulate consumption time
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
        
        pipeline.start(producer, processor, consumer);
        
        // Let it run for a while
        Thread.sleep(30000);
        
        pipeline.shutdown();
    }
}
```

## Parallel File Processing

Process multiple files concurrently with progress tracking.

```java
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.List;
import java.util.ArrayList;

public class ParallelFileProcessor {
    private final ExecutorService executor;
    private final AtomicInteger processedFiles = new AtomicInteger(0);
    private final AtomicInteger failedFiles = new AtomicInteger(0);
    private final AtomicLong totalBytesProcessed = new AtomicLong(0);
    
    public ParallelFileProcessor(int numThreads) {
        this.executor = Executors.newFixedThreadPool(numThreads);
    }
    
    public ProcessingResult processDirectory(Path directory, FileProcessor processor) 
            throws IOException, InterruptedException {
        
        List<Path> files = findFiles(directory);
        System.out.println("Found " + files.size() + " files to process");
        
        CountDownLatch latch = new CountDownLatch(files.size());
        long startTime = System.currentTimeMillis();
        
        // Submit all files for processing
        for (Path file : files) {
            executor.submit(new FileProcessingTask(file, processor, latch));
        }
        
        // Start progress monitoring
        Thread progressMonitor = startProgressMonitor(files.size(), startTime);
        
        // Wait for all files to be processed
        latch.await();
        progressMonitor.interrupt();
        
        long endTime = System.currentTimeMillis();
        
        return new ProcessingResult(
            files.size(),
            processedFiles.get(),
            failedFiles.get(),
            totalBytesProcessed.get(),
            endTime - startTime
        );
    }
    
    private List<Path> findFiles(Path directory) throws IOException {
        List<Path> files = new ArrayList<>();
        Files.walkFileTree(directory, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (attrs.isRegularFile()) {
                    files.add(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return files;
    }
    
    private Thread startProgressMonitor(int totalFiles, long startTime) {
        Thread monitor = new Thread(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(1000);
                    
                    int processed = processedFiles.get();
                    int failed = failedFiles.get();
                    long elapsed = System.currentTimeMillis() - startTime;
                    double progress = (double)(processed + failed) / totalFiles * 100;
                    
                    System.out.printf("Progress: %.1f%% (%d/%d) - Processed: %d, Failed: %d, " +
                        "Bytes: %d, Time: %ds%n",
                        progress, processed + failed, totalFiles, processed, failed,
                        totalBytesProcessed.get(), elapsed / 1000);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Progress-Monitor");
        
        monitor.setDaemon(true);
        monitor.start();
        return monitor;
    }
    
    public void shutdown() throws InterruptedException {
        executor.shutdown();
        executor.awaitTermination(60, TimeUnit.SECONDS);
    }
    
    // File processing task
    class FileProcessingTask implements Runnable {
        private final Path file;
        private final FileProcessor processor;
        private final CountDownLatch latch;
        
        public FileProcessingTask(Path file, FileProcessor processor, CountDownLatch latch) {
            this.file = file;
            this.processor = processor;
            this.latch = latch;
        }
        
        @Override
        public void run() {
            try {
                long fileSize = Files.size(file);
                processor.processFile(file);
                
                processedFiles.incrementAndGet();
                totalBytesProcessed.addAndGet(fileSize);
                
            } catch (Exception e) {
                failedFiles.incrementAndGet();
                System.err.println("Failed to process " + file + ": " + e.getMessage());
            } finally {
                latch.countDown();
            }
        }
    }
    
    // File processor interface
    interface FileProcessor {
        void processFile(Path file) throws IOException;
    }
    
    // Processing result
    static class ProcessingResult {
        public final int totalFiles;
        public final int processedFiles;
        public final int failedFiles;
        public final long totalBytes;
        public final long processingTimeMs;
        
        public ProcessingResult(int totalFiles, int processedFiles, int failedFiles,
                              long totalBytes, long processingTimeMs) {
            this.totalFiles = totalFiles;
            this.processedFiles = processedFiles;
            this.failedFiles = failedFiles;
            this.totalBytes = totalBytes;
            this.processingTimeMs = processingTimeMs;
        }
        
        @Override
        public String toString() {
            return String.format(
                "Processing Result: %d/%d files processed (%d failed), " +
                "%.2f MB processed in %.2f seconds (%.2f MB/s)",
                processedFiles, totalFiles, failedFiles,
                totalBytes / 1024.0 / 1024.0,
                processingTimeMs / 1000.0,
                (totalBytes / 1024.0 / 1024.0) / (processingTimeMs / 1000.0)
            );
        }
    }
    
    // Example file processors
    public static class WordCountProcessor implements FileProcessor {
        private final ConcurrentHashMap<String, AtomicInteger> wordCounts = new ConcurrentHashMap<>();
        
        @Override
        public void processFile(Path file) throws IOException {
            try (BufferedReader reader = Files.newBufferedReader(file)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] words = line.toLowerCase().split("\\W+");
                    for (String word : words) {
                        if (!word.isEmpty()) {
                            wordCounts.computeIfAbsent(word, k -> new AtomicInteger(0)).incrementAndGet();
                        }
                    }
                }
            }
        }
        
        public void printTopWords(int count) {
            wordCounts.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().get() - e1.getValue().get())
                .limit(count)
                .forEach(entry -> System.out.println(entry.getKey() + ": " + entry.getValue().get()));
        }
    }
    
    public static class FileHashProcessor implements FileProcessor {
        private final ConcurrentHashMap<Path, String> fileHashes = new ConcurrentHashMap<>();
        
        @Override
        public void processFile(Path file) throws IOException {
            try {
                java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
                byte[] bytes = Files.readAllBytes(file);
                byte[] hash = md.digest(bytes);
                
                StringBuilder sb = new StringBuilder();
                for (byte b : hash) {
                    sb.append(String.format("%02x", b));
                }
                
                fileHashes.put(file, sb.toString());
                
            } catch (java.security.NoSuchAlgorithmException e) {
                throw new IOException("MD5 algorithm not available", e);
            }
        }
        
        public void printHashes() {
            fileHashes.forEach((file, hash) -> 
                System.out.println(file.getFileName() + ": " + hash));
        }
    }
    
    // Example usage
    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length < 1) {
            System.out.println("Usage: java ParallelFileProcessor <directory>");
            return;
        }
        
        Path directory = Paths.get(args[0]);
        if (!Files.exists(directory) || !Files.isDirectory(directory)) {
            System.err.println("Directory does not exist: " + directory);
            return;
        }
        
        ParallelFileProcessor processor = new ParallelFileProcessor(
            Runtime.getRuntime().availableProcessors());
        
        try {
            // Process files with word counting
            WordCountProcessor wordCounter = new WordCountProcessor();
            ProcessingResult result = processor.processDirectory(directory, wordCounter);
            
            System.out.println("\n" + result);
            System.out.println("\nTop 10 words:");
            wordCounter.printTopWords(10);
            
        } finally {
            processor.shutdown();
        }
    }
}
```

## Cache Implementation

A thread-safe LRU cache with expiration and statistics.

```java
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Function;

public class ConcurrentLRUCache<K, V> {
    private final int maxSize;
    private final long expireAfterWriteNanos;
    private final ConcurrentHashMap<K, CacheEntry<V>> cache;
    private final ConcurrentLinkedQueue<K> accessOrder;
    private final ReadWriteLock evictionLock = new ReentrantReadWriteLock();
    private final ScheduledExecutorService cleanupExecutor;
    
    // Statistics
    private final AtomicLong hits = new AtomicLong(0);
    private final AtomicLong misses = new AtomicLong(0);
    private final AtomicLong evictions = new AtomicLong(0);
    private final AtomicLong expirations = new AtomicLong(0);
    
    public ConcurrentLRUCache(int maxSize, long expireAfterWriteMillis) {
        this.maxSize = maxSize;
        this.expireAfterWriteNanos = expireAfterWriteMillis * 1_000_000;
        this.cache = new ConcurrentHashMap<>(maxSize);
        this.accessOrder = new ConcurrentLinkedQueue<>();
        this.cleanupExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Cache-Cleanup");
            t.setDaemon(true);
            return t;
        });
        
        // Schedule periodic cleanup
        cleanupExecutor.scheduleAtFixedRate(this::cleanupExpired, 1, 1, TimeUnit.MINUTES);
    }
    
    public V get(K key) {
        CacheEntry<V> entry = cache.get(key);
        
        if (entry == null) {
            misses.incrementAndGet();
            return null;
        }
        
        if (isExpired(entry)) {
            cache.remove(key);
            expirations.incrementAndGet();
            misses.incrementAndGet();
            return null;
        }
        
        // Update access time and order
        entry.lastAccessTime = System.nanoTime();
        accessOrder.offer(key); // Add to end of queue
        
        hits.incrementAndGet();
        return entry.value;
    }
    
    public V get(K key, Function<K, V> loader) {
        V value = get(key);
        if (value != null) {
            return value;
        }
        
        // Load value if not in cache
        V loadedValue = loader.apply(key);
        if (loadedValue != null) {
            put(key, loadedValue);
        }
        
        return loadedValue;
    }
    
    public void put(K key, V value) {
        long now = System.nanoTime();
        CacheEntry<V> entry = new CacheEntry<>(value, now, now);
        
        CacheEntry<V> existing = cache.put(key, entry);
        if (existing == null) {
            accessOrder.offer(key);
            
            // Check if eviction is needed
            if (cache.size() > maxSize) {
                evictLRU();
            }
        }
    }
    
    public V remove(K key) {
        CacheEntry<V> entry = cache.remove(key);
        return entry != null ? entry.value : null;
    }
    
    public void clear() {
        cache.clear();
        accessOrder.clear();
    }
    
    public int size() {
        return cache.size();
    }
    
    public CacheStats getStats() {
        long totalRequests = hits.get() + misses.get();
        double hitRate = totalRequests > 0 ? (double) hits.get() / totalRequests : 0.0;
        
        return new CacheStats(
            hits.get(),
            misses.get(),
            hitRate,
            evictions.get(),
            expirations.get(),
            cache.size()
        );
    }
    
    private boolean isExpired(CacheEntry<V> entry) {
        return expireAfterWriteNanos > 0 && 
               (System.nanoTime() - entry.writeTime) > expireAfterWriteNanos;
    }
    
    private void evictLRU() {
        evictionLock.writeLock().lock();
        try {
            while (cache.size() > maxSize) {
                K lruKey = accessOrder.poll();
                if (lruKey != null && cache.remove(lruKey) != null) {
                    evictions.incrementAndGet();
                }
            }
        } finally {
            evictionLock.writeLock().unlock();
        }
    }
    
    private void cleanupExpired() {
        if (expireAfterWriteNanos <= 0) return;
        
        long now = System.nanoTime();
        cache.entrySet().removeIf(entry -> {
            if ((now - entry.getValue().writeTime) > expireAfterWriteNanos) {
                expirations.incrementAndGet();
                return true;
            }
            return false;
        });
    }
    
    public void shutdown() {
        cleanupExecutor.shutdown();
        try {
            cleanupExecutor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    // Cache entry
    private static class CacheEntry<V> {
        final V value;
        final long writeTime;
        volatile long lastAccessTime;
        
        CacheEntry(V value, long writeTime, long lastAccessTime) {
            this.value = value;
            this.writeTime = writeTime;
            this.lastAccessTime = lastAccessTime;
        }
    }
    
    // Cache statistics
    public static class CacheStats {
        public final long hits;
        public final long misses;
        public final double hitRate;
        public final long evictions;
        public final long expirations;
        public final int currentSize;
        
        public CacheStats(long hits, long misses, double hitRate, 
                         long evictions, long expirations, int currentSize) {
            this.hits = hits;
            this.misses = misses;
            this.hitRate = hitRate;
            this.evictions = evictions;
            this.expirations = expirations;
            this.currentSize = currentSize;
        }
        
        @Override
        public String toString() {
            return String.format(
                "CacheStats{hits=%d, misses=%d, hitRate=%.2f%%, evictions=%d, " +
                "expirations=%d, currentSize=%d}",
                hits, misses, hitRate * 100, evictions, expirations, currentSize
            );
        }
    }
    
    // Example usage and testing
    public static void main(String[] args) throws InterruptedException {
        ConcurrentLRUCache<String, String> cache = new ConcurrentLRUCache<>(100, 5000);
        
        // Test concurrent access
        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch latch = new CountDownLatch(1000);
        
        // Simulate concurrent cache operations
        for (int i = 0; i < 1000; i++) {
            final int taskId = i;
            executor.submit(() -> {
                try {
                    String key = "key" + (taskId % 50); // Some key overlap
                    
                    // Try to get from cache first
                    String value = cache.get(key, k -> {
                        // Simulate expensive computation
                        try {
                            Thread.sleep(10);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        return "computed-value-" + k;
                    });
                    
                    System.out.println("Task " + taskId + " got: " + value);
                    
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await();
        executor.shutdown();
        
        // Print statistics
        System.out.println("\nCache Statistics:");
        System.out.println(cache.getStats());
        
        // Test expiration
        System.out.println("\nWaiting for expiration...");
        Thread.sleep(6000);
        
        System.out.println("After expiration:");
        System.out.println(cache.getStats());
        
        cache.shutdown();
    }
}
```

## Summary

These real-world examples demonstrate practical applications of threading concepts:

**Web Server**: Shows how to handle multiple client requests concurrently using thread pools, with proper resource management and load testing.

**Data Pipeline**: Implements a multi-stage processing pipeline with producer-consumer pattern, demonstrating how to coordinate multiple processing stages.

**File Processing**: Parallel processing of files with progress monitoring, showing how to distribute work across multiple threads efficiently.

**Cache Implementation**: Thread-safe LRU cache with expiration, statistics, and concurrent access patterns commonly used in high-performance applications.

**Key Patterns Demonstrated:**
- Thread pool management and sizing
- Producer-consumer with blocking queues
- Concurrent data structures usage
- Progress monitoring and statistics
- Resource cleanup and shutdown procedures
- Error handling in concurrent environments
- Performance optimization techniques

These examples provide templates for building robust, scalable concurrent applications in real-world scenarios.

Next: [Complete Threading Documentation Index](00-Complete-Index.md)