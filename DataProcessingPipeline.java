import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Real-time Data Processing Pipeline demonstrating thread.join() usage
 * 
 * This application simulates a data processing system where:
 * 1. Multiple data collector threads gather data from different sources
 * 2. Main thread waits for all collectors using join()
 * 3. Processing continues only after all data is collected
 * 4. Results are aggregated and reported
 */
public class DataProcessingPipeline {
    
    public static void main(String[] args) {
        DataProcessingPipeline pipeline = new DataProcessingPipeline();
        pipeline.runPipeline();
    }
    
    public void runPipeline() {
        System.out.println("🚀 Real-time Data Processing Pipeline Started");
        System.out.println("=" + "=".repeat(50));
        
        // Define data sources to collect from
        DataSource[] dataSources = {
            new DataSource("Database-1", "Customer Orders", 1000, 150),
            new DataSource("API-Service", "Product Inventory", 800, 200),
            new DataSource("File-System", "Log Files", 1200, 100),
            new DataSource("Message-Queue", "Real-time Events", 600, 300),
            new DataSource("External-API", "Market Data", 900, 250)
        };
        
        // Stage 1: Create data collector threads
        System.out.println("📡 Stage 1: Initializing data collectors...");
        List<DataCollectorThread> collectors = new ArrayList<>();
        
        for (int i = 0; i < dataSources.length; i++) {
            DataCollectorThread collector = new DataCollectorThread(dataSources[i], i + 1);
            collectors.add(collector);
        }
        
        // Stage 2: Start all data collection concurrently
        System.out.println("🔄 Stage 2: Starting concurrent data collection...\n");
        long pipelineStartTime = System.currentTimeMillis();
        
        for (DataCollectorThread collector : collectors) {
            collector.start();
        }
        
        // Stage 3: Monitor progress while waiting
        Thread progressMonitor = startProgressMonitor(collectors);
        
        // Stage 4: Use join() to wait for all collectors to complete
        System.out.println("⏳ Stage 4: Waiting for all data collectors to complete...\n");
        List<CollectionResult> results = new ArrayList<>();
        
        for (DataCollectorThread collector : collectors) {
            try {
                // join() ensures we wait for each collector to finish
                collector.join();
                results.add(collector.getResult());
                
                System.out.println("✅ Collector " + collector.getCollectorId() + 
                    " (" + collector.getDataSource().name + ") joined successfully");
                
            } catch (InterruptedException e) {
                System.err.println("❌ Collection interrupted for: " + collector.getDataSource().name);
                Thread.currentThread().interrupt();
                return;
            }
        }
        
        // Stop progress monitor
        progressMonitor.interrupt();
        
        long totalCollectionTime = System.currentTimeMillis() - pipelineStartTime;
        
        // Stage 5: All data collected - proceed with processing
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🎯 ALL DATA COLLECTION COMPLETED!");
        System.out.println("Total collection time: " + totalCollectionTime + "ms");
        System.out.println("=".repeat(60) + "\n");
        
        // Stage 6: Process collected data
        processCollectedData(results);
        
        // Stage 7: Generate final report
        generateFinalReport(results, totalCollectionTime);
        
        System.out.println("\n🏁 Pipeline completed successfully!");
    }
    
    private Thread startProgressMonitor(List<DataCollectorThread> collectors) {
        Thread monitor = new Thread(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(2000); // Update every 2 seconds
                    
                    System.out.println("📊 Progress Update:");
                    for (DataCollectorThread collector : collectors) {
                        if (collector.isAlive()) {
                            System.out.println("  🔄 " + collector.getDataSource().name + 
                                ": " + collector.getProgress() + "% complete");
                        } else {
                            System.out.println("  ✅ " + collector.getDataSource().name + ": COMPLETED");
                        }
                    }
                    System.out.println();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Progress-Monitor");
        
        monitor.setDaemon(true);
        monitor.start();
        return monitor;
    }
    
    private void processCollectedData(List<CollectionResult> results) {
        System.out.println("🔧 Stage 6: Processing collected data...");
        
        // Simulate data processing that can only start after ALL data is collected
        for (CollectionResult result : results) {
            if (result.success) {
                System.out.println("  Processing " + result.recordsCollected + 
                    " records from " + result.sourceName + "...");
                
                // Simulate processing time
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        
        System.out.println("✅ Data processing completed.\n");
    }
    
    private void generateFinalReport(List<CollectionResult> results, long totalTime) {
        System.out.println("📋 Stage 7: Generating Final Report");
        System.out.println("-".repeat(40));
        
        long totalRecords = 0;
        long totalBytes = 0;
        int successfulSources = 0;
        int failedSources = 0;
        
        for (CollectionResult result : results) {
            if (result.success) {
                successfulSources++;
                totalRecords += result.recordsCollected;
                totalBytes += result.bytesProcessed;
                
                System.out.printf("✅ %-15s: %,6d records (%s) in %,4dms%n",
                    result.sourceName,
                    result.recordsCollected,
                    formatBytes(result.bytesProcessed),
                    result.collectionTimeMs);
            } else {
                failedSources++;
                System.out.printf("❌ %-15s: FAILED - %s%n",
                    result.sourceName, result.errorMessage);
            }
        }
        
        System.out.println("-".repeat(40));
        System.out.printf("📊 SUMMARY:%n");
        System.out.printf("   Total Sources: %d%n", results.size());
        System.out.printf("   Successful: %d%n", successfulSources);
        System.out.printf("   Failed: %d%n", failedSources);
        System.out.printf("   Total Records: %,d%n", totalRecords);
        System.out.printf("   Total Data: %s%n", formatBytes(totalBytes));
        System.out.printf("   Pipeline Time: %,dms%n", totalTime);
        System.out.printf("   Throughput: %,.0f records/sec%n", 
            totalRecords * 1000.0 / totalTime);
    }
    
    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }
}

/**
 * Data source configuration
 */
class DataSource {
    final String name;
    final String description;
    final int expectedRecords;
    final int avgProcessingTimeMs;
    
    public DataSource(String name, String description, int expectedRecords, int avgProcessingTimeMs) {
        this.name = name;
        this.description = description;
        this.expectedRecords = expectedRecords;
        this.avgProcessingTimeMs = avgProcessingTimeMs;
    }
}

/**
 * Thread that collects data from a specific source
 */
class DataCollectorThread extends Thread {
    private final DataSource dataSource;
    private final int collectorId;
    private final AtomicInteger recordsProcessed = new AtomicInteger(0);
    private final AtomicLong bytesProcessed = new AtomicLong(0);
    private CollectionResult result;
    
    public DataCollectorThread(DataSource dataSource, int collectorId) {
        super("Collector-" + collectorId);
        this.dataSource = dataSource;
        this.collectorId = collectorId;
    }
    
    @Override
    public void run() {
        long startTime = System.currentTimeMillis();
        
        try {
            System.out.println("🔄 [Collector-" + collectorId + "] Starting collection from: " + 
                dataSource.name + " (expecting " + dataSource.expectedRecords + " records)");
            
            // Simulate data collection with realistic progress
            collectData();
            
            long collectionTime = System.currentTimeMillis() - startTime;
            
            result = new CollectionResult(
                dataSource.name,
                true,
                recordsProcessed.get(),
                bytesProcessed.get(),
                collectionTime,
                null
            );
            
            System.out.println("✅ [Collector-" + collectorId + "] Completed: " + dataSource.name + 
                " - " + recordsProcessed.get() + " records in " + collectionTime + "ms");
                
        } catch (InterruptedException e) {
            long collectionTime = System.currentTimeMillis() - startTime;
            result = new CollectionResult(
                dataSource.name,
                false,
                recordsProcessed.get(),
                bytesProcessed.get(),
                collectionTime,
                "Collection interrupted"
            );
            System.out.println("❌ [Collector-" + collectorId + "] Interrupted: " + dataSource.name);
            Thread.currentThread().interrupt();
            
        } catch (Exception e) {
            long collectionTime = System.currentTimeMillis() - startTime;
            result = new CollectionResult(
                dataSource.name,
                false,
                recordsProcessed.get(),
                bytesProcessed.get(),
                collectionTime,
                e.getMessage()
            );
            System.out.println("❌ [Collector-" + collectorId + "] Failed: " + dataSource.name + 
                " - " + e.getMessage());
        }
    }
    
    private void collectData() throws InterruptedException {
        Random random = new Random();
        int totalRecords = dataSource.expectedRecords + random.nextInt(200) - 100; // ±100 variance
        
        for (int i = 0; i < totalRecords; i++) {
            // Simulate variable processing time per record
            int processingTime = dataSource.avgProcessingTimeMs / totalRecords + 
                random.nextInt(10); // Small random variation
            
            Thread.sleep(processingTime);
            
            // Simulate record processing
            recordsProcessed.incrementAndGet();
            bytesProcessed.addAndGet(100 + random.nextInt(400)); // 100-500 bytes per record
            
            // Check for interruption
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("Collection cancelled");
            }
        }
    }
    
    public int getProgress() {
        if (dataSource.expectedRecords == 0) return 100;
        return Math.min(100, (recordsProcessed.get() * 100) / dataSource.expectedRecords);
    }
    
    public CollectionResult getResult() {
        return result;
    }
    
    public DataSource getDataSource() {
        return dataSource;
    }
    
    public int getCollectorId() {
        return collectorId;
    }
}

/**
 * Result of a data collection operation
 */
class CollectionResult {
    final String sourceName;
    final boolean success;
    final int recordsCollected;
    final long bytesProcessed;
    final long collectionTimeMs;
    final String errorMessage;
    
    public CollectionResult(String sourceName, boolean success, int recordsCollected,
                           long bytesProcessed, long collectionTimeMs, String errorMessage) {
        this.sourceName = sourceName;
        this.success = success;
        this.recordsCollected = recordsCollected;
        this.bytesProcessed = bytesProcessed;
        this.collectionTimeMs = collectionTimeMs;
        this.errorMessage = errorMessage;
    }
}