import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Real-time File Download Manager demonstrating thread.join() usage
 * 
 * This application simulates downloading multiple files concurrently,
 * then uses join() to wait for all downloads to complete before
 * proceeding to post-processing stages.
 */
public class FileDownloadManager {
    
    public static void main(String[] args) {
        FileDownloadManager manager = new FileDownloadManager();
        
        // Simulate downloading multiple files
        String[] fileUrls = {
            "https://example.com/file1.zip",
            "https://example.com/file2.pdf", 
            "https://example.com/file3.txt",
            "https://example.com/file4.jpg",
            "https://example.com/file5.mp4"
        };
        
        manager.downloadAndProcess(fileUrls);
    }
    
    public void downloadAndProcess(String[] urls) {
        System.out.println("=== Multi-Stage File Download Manager ===");
        System.out.println("Starting download of " + urls.length + " files...\n");
        
        // Stage 1: Create download threads
        List<DownloadThread> downloadThreads = new ArrayList<>();
        
        for (int i = 0; i < urls.length; i++) {
            String filename = "file" + (i + 1) + getFileExtension(urls[i]);
            DownloadThread downloadThread = new DownloadThread(urls[i], filename, i + 1);
            downloadThreads.add(downloadThread);
        }
        
        // Stage 2: Start all downloads concurrently
        long startTime = System.currentTimeMillis();
        
        for (DownloadThread thread : downloadThreads) {
            thread.start();
        }
        
        System.out.println("All download threads started. Waiting for completion...\n");
        
        // Stage 3: Use join() to wait for all downloads to complete
        List<DownloadResult> results = new ArrayList<>();
        
        for (DownloadThread thread : downloadThreads) {
            try {
                // join() blocks until this thread completes
                thread.join();
                results.add(thread.getResult());
                
                System.out.println("✓ " + thread.getFilename() + " download thread joined");
                
            } catch (InterruptedException e) {
                System.err.println("Download interrupted: " + thread.getFilename());
                Thread.currentThread().interrupt();
                return;
            }
        }
        
        long totalTime = System.currentTimeMillis() - startTime;
        
        // Stage 4: All downloads complete - proceed with post-processing
        System.out.println("\n" + "=".repeat(50));
        System.out.println("ALL DOWNLOADS COMPLETED!");
        System.out.println("Total time: " + totalTime + "ms");
        System.out.println("=".repeat(50) + "\n");
        
        // Stage 5: Post-processing (only starts after all downloads finish)
        processDownloadResults(results);
        
        // Stage 6: Cleanup and verification
        performCleanupAndVerification(results);
        
        System.out.println("\n[SUCCESS] All stages completed successfully!");
    }
    
    private void processDownloadResults(List<DownloadResult> results) {
        System.out.println("[PROCESSING] Processing download results...");
        
        long totalBytes = 0;
        int successCount = 0;
        int failureCount = 0;
        
        for (DownloadResult result : results) {
            if (result.success) {
                successCount++;
                totalBytes += result.bytesDownloaded;
                System.out.println("  [OK] " + result.filename + " - " + 
                    formatBytes(result.bytesDownloaded) + " in " + result.downloadTimeMs + "ms");
            } else {
                failureCount++;
                System.out.println("  [FAIL] " + result.filename + " - Failed: " + result.errorMessage);
            }
        }
        
        System.out.println("\nSummary:");
        System.out.println("  Successful: " + successCount);
        System.out.println("  Failed: " + failureCount);
        System.out.println("  Total data: " + formatBytes(totalBytes));
        
        // Simulate processing time
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    private void performCleanupAndVerification(List<DownloadResult> results) {
        System.out.println("\n[INFO] Performing cleanup and verification...");
        
        for (DownloadResult result : results) {
            if (result.success) {
                // Simulate file verification
                try {
                    Thread.sleep(200);
                System.out.println("  [VERIFIED] Verified: " + result.filename);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        
        System.out.println("Cleanup completed.");
    }
    
    private String getFileExtension(String url) {
        if (url.contains(".zip")) return ".zip";
        if (url.contains(".pdf")) return ".pdf";
        if (url.contains(".txt")) return ".txt";
        if (url.contains(".jpg")) return ".jpg";
        if (url.contains(".mp4")) return ".mp4";
        return ".dat";
    }
    
    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }
}

/**
 * Download thread that simulates downloading a file
 */
class DownloadThread extends Thread {
    private final String url;
    private final String filename;
    private final int threadId;
    private DownloadResult result;
    
    public DownloadThread(String url, String filename, int threadId) {
        super("Download-" + threadId);
        this.url = url;
        this.filename = filename;
        this.threadId = threadId;
    }
    
    @Override
    public void run() {
        long startTime = System.currentTimeMillis();
        
        try {
            System.out.println("[DOWNLOAD] [Thread-" + threadId + "] Starting download: " + filename);
            
            // Simulate download with progress updates
            long fileSize = simulateDownload();
            
            long downloadTime = System.currentTimeMillis() - startTime;
            
            result = new DownloadResult(filename, true, fileSize, downloadTime, null);
            
            System.out.println("[COMPLETE] [Thread-" + threadId + "] Completed: " + filename + 
                " (" + formatBytes(fileSize) + " in " + downloadTime + "ms)");
                
        } catch (InterruptedException e) {
            long downloadTime = System.currentTimeMillis() - startTime;
            result = new DownloadResult(filename, false, 0, downloadTime, "Download interrupted");
            System.out.println("[INTERRUPT] [Thread-" + threadId + "] Interrupted: " + filename);
            Thread.currentThread().interrupt();
            
        } catch (Exception e) {
            long downloadTime = System.currentTimeMillis() - startTime;
            result = new DownloadResult(filename, false, 0, downloadTime, e.getMessage());
            System.out.println("[ERROR] [Thread-" + threadId + "] Failed: " + filename + " - " + e.getMessage());
        }
    }
    
    private long simulateDownload() throws InterruptedException {
        // Simulate different file sizes and download speeds
        Random random = new Random();
        long fileSize = 1024 * 1024 * (1 + random.nextInt(10)); // 1-10 MB
        int chunks = 20;
        long chunkSize = fileSize / chunks;
        
        AtomicLong downloaded = new AtomicLong(0);
        
        for (int i = 0; i < chunks; i++) {
            // Simulate network delay
            Thread.sleep(50 + random.nextInt(200)); // 50-250ms per chunk
            
            downloaded.addAndGet(chunkSize);
            
            // Show progress every few chunks
            if (i % 5 == 0 || i == chunks - 1) {
                double progress = (double) downloaded.get() / fileSize * 100;
                System.out.printf("[PROGRESS] [Thread-%d] %s: %.1f%% (%s/%s)%n", 
                    threadId, filename, progress, 
                    formatBytes(downloaded.get()), formatBytes(fileSize));
            }
            
            // Check for interruption
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("Download cancelled");
            }
        }
        
        return fileSize;
    }
    
    public DownloadResult getResult() {
        return result;
    }
    
    public String getFilename() {
        return filename;
    }
    
    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }
}

/**
 * Result of a download operation
 */
class DownloadResult {
    final String filename;
    final boolean success;
    final long bytesDownloaded;
    final long downloadTimeMs;
    final String errorMessage;
    
    public DownloadResult(String filename, boolean success, long bytesDownloaded, 
                         long downloadTimeMs, String errorMessage) {
        this.filename = filename;
        this.success = success;
        this.bytesDownloaded = bytesDownloaded;
        this.downloadTimeMs = downloadTimeMs;
        this.errorMessage = errorMessage;
    }
}