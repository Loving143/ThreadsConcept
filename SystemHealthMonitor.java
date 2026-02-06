import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Real-time System Health Monitor demonstrating thread.join() with timeout
 * 
 * This application simulates a system health monitoring tool that:
 * 1. Launches multiple health check threads for different system components
 * 2. Uses join(timeout) to wait for health checks with time limits
 * 3. Takes action based on which checks complete vs timeout
 * 4. Provides real-time status updates
 */
public class SystemHealthMonitor {
    
    private static final long HEALTH_CHECK_TIMEOUT_MS = 5000; // 5 seconds timeout
    
    public static void main(String[] args) {
        SystemHealthMonitor monitor = new SystemHealthMonitor();
        monitor.runHealthCheck();
    }
    
    public void runHealthCheck() {
        System.out.println("🏥 System Health Monitor - Starting Comprehensive Check");
        System.out.println("=" + "=".repeat(60));
        System.out.println("⏰ Health check timeout: " + HEALTH_CHECK_TIMEOUT_MS + "ms\n");
        
        // Define system components to check
        SystemComponent[] components = {
            new SystemComponent("Database", "Primary PostgreSQL DB", 2000, 0.95),
            new SystemComponent("Web-Server", "Apache HTTP Server", 1500, 0.98),
            new SystemComponent("Cache", "Redis Cache Cluster", 1000, 0.99),
            new SystemComponent("Message-Queue", "RabbitMQ Service", 3000, 0.90),
            new SystemComponent("File-System", "Storage Mount Points", 2500, 0.85),
            new SystemComponent("External-API", "Third-party Services", 4000, 0.70), // Might timeout
            new SystemComponent("Load-Balancer", "HAProxy Instance", 1200, 0.95),
            new SystemComponent("Monitoring", "Prometheus/Grafana", 6000, 0.60) // Likely to timeout
        };
        
        // Stage 1: Create health check threads
        System.out.println("🔧 Stage 1: Initializing health check threads...");
        List<HealthCheckThread> healthCheckers = new ArrayList<>();
        
        for (int i = 0; i < components.length; i++) {
            HealthCheckThread checker = new HealthCheckThread(components[i], i + 1);
            healthCheckers.add(checker);
        }
        
        // Stage 2: Start all health checks concurrently
        System.out.println("🚀 Stage 2: Starting concurrent health checks...\n");
        long monitoringStartTime = System.currentTimeMillis();
        
        for (HealthCheckThread checker : healthCheckers) {
            checker.start();
        }
        
        // Stage 3: Start real-time status monitor
        Thread statusMonitor = startStatusMonitor(healthCheckers);
        
        // Stage 4: Use join(timeout) to wait for health checks with time limits
        System.out.println("⏳ Stage 4: Waiting for health checks (with timeout)...\n");
        List<HealthCheckResult> results = new ArrayList<>();
        
        for (HealthCheckThread checker : healthCheckers) {
            try {
                // join(timeout) - wait maximum HEALTH_CHECK_TIMEOUT_MS
                boolean completedInTime = checker.join(HEALTH_CHECK_TIMEOUT_MS);
                
                if (completedInTime) {
                    // Thread completed within timeout
                    results.add(checker.getResult());
                    System.out.println("✅ " + checker.getComponent().name + 
                        " health check completed within timeout");
                } else {
                    // Thread didn't complete within timeout
                    checker.interrupt(); // Try to stop the long-running check
                    
                    HealthCheckResult timeoutResult = new HealthCheckResult(
                        checker.getComponent().name,
                        HealthStatus.TIMEOUT,
                        HEALTH_CHECK_TIMEOUT_MS,
                        "Health check timed out after " + HEALTH_CHECK_TIMEOUT_MS + "ms",
                        0.0
                    );
                    results.add(timeoutResult);
                    
                    System.out.println("⏰ " + checker.getComponent().name + 
                        " health check TIMED OUT (>" + HEALTH_CHECK_TIMEOUT_MS + "ms)");
                }
                
            } catch (InterruptedException e) {
                System.err.println("❌ Health check monitoring interrupted");
                Thread.currentThread().interrupt();
                return;
            }
        }
        
        // Stop status monitor
        statusMonitor.interrupt();
        
        long totalMonitoringTime = System.currentTimeMillis() - monitoringStartTime;
        
        // Stage 5: Analyze results and determine system health
        System.out.println("\n" + "=".repeat(70));
        System.out.println("📊 HEALTH CHECK ANALYSIS COMPLETE");
        System.out.println("Total monitoring time: " + totalMonitoringTime + "ms");
        System.out.println("=".repeat(70) + "\n");
        
        // Stage 6: Generate health report
        SystemHealthReport report = generateHealthReport(results);
        
        // Stage 7: Take action based on health status
        takeActionBasedOnHealth(report);
        
        System.out.println("\n🏁 System health monitoring completed!");
    }
    
    private Thread startStatusMonitor(List<HealthCheckThread> checkers) {
        Thread monitor = new Thread(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(1000); // Update every second
                    
                    System.out.println("📡 Real-time Status:");
                    for (HealthCheckThread checker : checkers) {
                        if (checker.isAlive()) {
                            System.out.println("  🔄 " + checker.getComponent().name + 
                                ": Checking... (" + checker.getElapsedTime() + "ms)");
                        } else if (checker.getResult() != null) {
                            HealthStatus status = checker.getResult().status;
                            String emoji = status == HealthStatus.HEALTHY ? "✅" : 
                                          status == HealthStatus.UNHEALTHY ? "❌" : "⚠️";
                            System.out.println("  " + emoji + " " + checker.getComponent().name + 
                                ": " + status);
                        }
                    }
                    System.out.println();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Status-Monitor");
        
        monitor.setDaemon(true);
        monitor.start();
        return monitor;
    }
    
    private SystemHealthReport generateHealthReport(List<HealthCheckResult> results) {
        System.out.println("📋 System Health Report");
        System.out.println("-".repeat(50));
        
        int healthy = 0, unhealthy = 0, degraded = 0, timeout = 0;
        double totalResponseTime = 0;
        int responseTimeCount = 0;
        
        for (HealthCheckResult result : results) {
            String emoji;
            switch (result.status) {
                case HEALTHY:
                    healthy++;
                    emoji = "✅";
                    totalResponseTime += result.responseTimeMs;
                    responseTimeCount++;
                    break;
                case UNHEALTHY:
                    unhealthy++;
                    emoji = "❌";
                    break;
                case DEGRADED:
                    degraded++;
                    emoji = "⚠️";
                    totalResponseTime += result.responseTimeMs;
                    responseTimeCount++;
                    break;
                case TIMEOUT:
                    timeout++;
                    emoji = "⏰";
                    break;
                default:
                    emoji = "❓";
            }
            
            System.out.printf("%s %-15s: %-10s (%4dms) - %s%n",
                emoji, result.componentName, result.status, 
                result.responseTimeMs, result.details);
        }
        
        double avgResponseTime = responseTimeCount > 0 ? totalResponseTime / responseTimeCount : 0;
        
        System.out.println("-".repeat(50));
        System.out.printf("📊 SUMMARY:%n");
        System.out.printf("   Total Components: %d%n", results.size());
        System.out.printf("   Healthy: %d%n", healthy);
        System.out.printf("   Degraded: %d%n", degraded);
        System.out.printf("   Unhealthy: %d%n", unhealthy);
        System.out.printf("   Timed Out: %d%n", timeout);
        System.out.printf("   Avg Response Time: %.0fms%n", avgResponseTime);
        
        return new SystemHealthReport(healthy, unhealthy, degraded, timeout, avgResponseTime);
    }
    
    private void takeActionBasedOnHealth(SystemHealthReport report) {
        System.out.println("\n🎯 Taking Action Based on Health Status:");
        
        double healthPercentage = (double) report.healthy / 
            (report.healthy + report.unhealthy + report.degraded + report.timeout) * 100;
        
        if (healthPercentage >= 90) {
            System.out.println("🟢 SYSTEM STATUS: EXCELLENT (" + String.format("%.1f", healthPercentage) + "% healthy)");
            System.out.println("   Action: Continue normal operations");
            
        } else if (healthPercentage >= 75) {
            System.out.println("🟡 SYSTEM STATUS: GOOD (" + String.format("%.1f", healthPercentage) + "% healthy)");
            System.out.println("   Action: Monitor degraded components closely");
            
        } else if (healthPercentage >= 50) {
            System.out.println("🟠 SYSTEM STATUS: DEGRADED (" + String.format("%.1f", healthPercentage) + "% healthy)");
            System.out.println("   Action: Alert operations team, investigate issues");
            
        } else {
            System.out.println("🔴 SYSTEM STATUS: CRITICAL (" + String.format("%.1f", healthPercentage) + "% healthy)");
            System.out.println("   Action: IMMEDIATE ATTENTION REQUIRED - Escalate to on-call engineer");
        }
        
        if (report.timeout > 0) {
            System.out.println("⚠️  WARNING: " + report.timeout + " components timed out - may indicate network issues");
        }
        
        if (report.avgResponseTime > 3000) {
            System.out.println("⚠️  WARNING: High average response time (" + 
                String.format("%.0f", report.avgResponseTime) + "ms) - performance degradation detected");
        }
    }
}

/**
 * System component to monitor
 */
class SystemComponent {
    final String name;
    final String description;
    final int expectedResponseTimeMs;
    final double healthProbability; // Probability of being healthy (0.0 to 1.0)
    
    public SystemComponent(String name, String description, int expectedResponseTimeMs, double healthProbability) {
        this.name = name;
        this.description = description;
        this.expectedResponseTimeMs = expectedResponseTimeMs;
        this.healthProbability = healthProbability;
    }
}

/**
 * Health check thread for a specific component
 */
class HealthCheckThread extends Thread {
    private final SystemComponent component;
    private final int checkerId;
    private final long startTime;
    private HealthCheckResult result;
    
    public HealthCheckThread(SystemComponent component, int checkerId) {
        super("HealthCheck-" + checkerId);
        this.component = component;
        this.checkerId = checkerId;
        this.startTime = System.currentTimeMillis();
    }
    
    @Override
    public void run() {
        long checkStartTime = System.currentTimeMillis();
        
        try {
            System.out.println("🔍 [Check-" + checkerId + "] Starting health check: " + component.name);
            
            // Simulate health check
            HealthCheckResult checkResult = performHealthCheck();
            
            long checkTime = System.currentTimeMillis() - checkStartTime;
            
            result = new HealthCheckResult(
                component.name,
                checkResult.status,
                checkTime,
                checkResult.details,
                checkResult.healthScore
            );
            
            String emoji = result.status == HealthStatus.HEALTHY ? "✅" : 
                          result.status == HealthStatus.UNHEALTHY ? "❌" : "⚠️";
            
            System.out.println(emoji + " [Check-" + checkerId + "] " + component.name + 
                ": " + result.status + " (" + checkTime + "ms)");
                
        } catch (InterruptedException e) {
            long checkTime = System.currentTimeMillis() - checkStartTime;
            result = new HealthCheckResult(
                component.name,
                HealthStatus.TIMEOUT,
                checkTime,
                "Health check was interrupted",
                0.0
            );
            System.out.println("⏰ [Check-" + checkerId + "] " + component.name + ": INTERRUPTED");
            Thread.currentThread().interrupt();
            
        } catch (Exception e) {
            long checkTime = System.currentTimeMillis() - checkStartTime;
            result = new HealthCheckResult(
                component.name,
                HealthStatus.UNHEALTHY,
                checkTime,
                "Health check failed: " + e.getMessage(),
                0.0
            );
            System.out.println("❌ [Check-" + checkerId + "] " + component.name + ": FAILED - " + e.getMessage());
        }
    }
    
    private HealthCheckResult performHealthCheck() throws InterruptedException {
        Random random = new Random();
        
        // Simulate variable response time
        int actualResponseTime = component.expectedResponseTimeMs + 
            random.nextInt(1000) - 500; // ±500ms variance
        actualResponseTime = Math.max(100, actualResponseTime); // Minimum 100ms
        
        Thread.sleep(actualResponseTime);
        
        // Check for interruption
        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException("Health check cancelled");
        }
        
        // Determine health status based on probability
        double healthRoll = random.nextDouble();
        HealthStatus status;
        String details;
        double healthScore;
        
        if (healthRoll <= component.healthProbability) {
            if (actualResponseTime <= component.expectedResponseTimeMs) {
                status = HealthStatus.HEALTHY;
                details = "All systems operational";
                healthScore = 1.0;
            } else {
                status = HealthStatus.DEGRADED;
                details = "Slower than expected response time";
                healthScore = 0.7;
            }
        } else {
            status = HealthStatus.UNHEALTHY;
            details = "Component not responding correctly";
            healthScore = 0.0;
        }
        
        return new HealthCheckResult(component.name, status, actualResponseTime, details, healthScore);
    }
    
    public long getElapsedTime() {
        return System.currentTimeMillis() - startTime;
    }
    
    public HealthCheckResult getResult() {
        return result;
    }
    
    public SystemComponent getComponent() {
        return component;
    }
}

/**
 * Health status enumeration
 */
enum HealthStatus {
    HEALTHY, DEGRADED, UNHEALTHY, TIMEOUT
}

/**
 * Result of a health check
 */
class HealthCheckResult {
    final String componentName;
    final HealthStatus status;
    final long responseTimeMs;
    final String details;
    final double healthScore;
    
    public HealthCheckResult(String componentName, HealthStatus status, long responseTimeMs,
                           String details, double healthScore) {
        this.componentName = componentName;
        this.status = status;
        this.responseTimeMs = responseTimeMs;
        this.details = details;
        this.healthScore = healthScore;
    }
}

/**
 * Overall system health report
 */
class SystemHealthReport {
    final int healthy;
    final int unhealthy;
    final int degraded;
    final int timeout;
    final double avgResponseTime;
    
    public SystemHealthReport(int healthy, int unhealthy, int degraded, int timeout, double avgResponseTime) {
        this.healthy = healthy;
        this.unhealthy = unhealthy;
        this.degraded = degraded;
        this.timeout = timeout;
        this.avgResponseTime = avgResponseTime;
    }
}