import java.util.concurrent.*;

/**
 * Tea Shop using BlockingQueue
 * Demonstrates BlockingQueue's automatic blocking behavior
 * 
 * BlockingQueue automatically handles:
 * - Blocking when queue is empty (take())
 * - Blocking when queue is full (put())
 * - Thread synchronization
 * - No need for explicit wait/notify
 */
public class TeaShopBlockingQueue {
    public static void main(String[] args) {
        System.out.println("=== REAL Chai Dukaan (BlockingQueue) ===");
        System.out.println("Queue Capacity: 5 cups\n");
        
        // ArrayBlockingQueue - Fixed size queue
        BlockingQueue<String> teaQueue = new ArrayBlockingQueue<>(5);
        
        // Create threads
        Thread chaiwala = new Thread(new Chaiwala(teaQueue), "Chaiwala");
        Thread c1 = new Thread(new Customer(teaQueue, "Ramesh"));
        Thread c2 = new Thread(new Customer(teaQueue, "Suresh"));
        Thread c3 = new Thread(new Customer(teaQueue, "Mahesh"));
        
        // Start all threads
        chaiwala.start();
        c1.start();
        c2.start();
        c3.start();
        
        // Wait for all to complete
        try {
            chaiwala.join();
            c1.join();
            c2.join();
            c3.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        System.out.println("\n=== Dukaan Band Ho Gayi ===");
    }
}

/**
 * Chaiwala - Producer
 * Chai banata hai aur queue mein dalta hai
 */
class Chaiwala implements Runnable {
    private BlockingQueue<String> teaQueue;
    
    Chaiwala(BlockingQueue<String> teaQueue) {
        this.teaQueue = teaQueue;
    }
    
    @Override
    public void run() {
        try {
            for (int i = 1; i <= 10; i++) {
                System.out.println("Chaiwala: Chai bana raha hoon...");
                Thread.sleep(800); // Chai banane mein time
                
                // put() - Blocks if queue is full
                teaQueue.put("Chai Cup #" + i);
                
                System.out.println("Chaiwala: Chai ready! (Queue size: " + 
                    teaQueue.size() + "/5)");
            }
            System.out.println("\nChaiwala: Aaj ke liye dukaan band!");
            
        } catch (InterruptedException e) {
            System.out.println("Chaiwala: Interrupted!");
            Thread.currentThread().interrupt();
        }
    }
}

/**
 * Customer - Consumer
 * Queue se chai leta hai aur peeta hai
 */
class Customer implements Runnable {
    private BlockingQueue<String> teaQueue;
    private String name;
    
    Customer(BlockingQueue<String> teaQueue, String name) {
        this.teaQueue = teaQueue;
        this.name = name;
    }
    
    @Override
    public void run() {
        try {
            for (int i = 1; i <= 3; i++) {
                System.out.println(name + ": Chai chahiye!");
                
                // take() - Blocks if queue is empty
                String tea = teaQueue.take();
                
                System.out.println(name + ": Mil gayi -> " + tea);
                Thread.sleep(1000); // Chai peene mein time
            }
            System.out.println("\n" + name + ": Bahut mast chai thi!");
            
        } catch (InterruptedException e) {
            System.out.println(name + ": Interrupted!");
            Thread.currentThread().interrupt();
        }
    }
}