/**
 * Tea Shop Example - Producer-Consumer Pattern
 * Demonstrates wait() and notify() mechanism
 * 
 * Chaiwala (Producer) chai banata hai
 * Customer (Consumer) chai peeta hai
 */
public class TeaShop {
    public static void main(String[] args) {
        System.out.println("=== Chai Ki Dukaan Khul Gayi ===");
        System.out.println("Chaiwala aur Customer dono aa gaye!\n");
        
        TeaStall stall = new TeaStall();
        
        Chaiwala chaiwala = new Chaiwala(stall);
        Customer customer = new Customer(stall);
        
        chaiwala.start();
        customer.start();
        
        // Wait for both threads to complete
        try {
            chaiwala.join();
            customer.join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        
        System.out.println("\n=== Dukaan Band Ho Gayi ===");
    }
}

/**
 * TeaStall - Shared resource between Chaiwala and Customer
 */
class TeaStall {
    private boolean isTeaReady = false;
    
    public synchronized void makeTea() throws InterruptedException {
        while (isTeaReady) {
            System.out.println("Chaiwala: Cup bhara hai, ruk jaata hoon (wait)");
            wait(); // chai peene wala abhi peeya nahi
        }
        
        System.out.println("Chaiwala: Chai bana raha hoon...");
        Thread.sleep(1000); // Chai banane mein time lagta hai
        isTeaReady = true;
        
        System.out.println("Chaiwala: Chai ready hai, peelo!");
        notify(); // customer ko jaga do
    }
    
    public synchronized void drinkTea() throws InterruptedException {
        while (!isTeaReady) {
            System.out.println("Customer: Chai nahi bani, wait kar raha hoon (wait)");
            wait(); // chai bani hi nahi
        }
        
        System.out.println("Customer: Chai pee raha hoon...");
        Thread.sleep(1000); // Chai peene mein time lagta hai
        isTeaReady = false;
        
        System.out.println("Customer: Chai khatam, aur bana do!");
        notify(); // chaiwala ko jaga do
    }
}

/**
 * Chaiwala - Producer Thread
 * Chai banata hai
 */
class Chaiwala extends Thread {
    private TeaStall stall;
    
    Chaiwala(TeaStall stall) {
        super("Chaiwala-Thread");
        this.stall = stall;
    }
    
    public void run() {
        try {
            for (int i = 1; i <= 3; i++) {
                System.out.println("\n--- Round " + i + " ---");
                stall.makeTea();
            }
            System.out.println("\nChaiwala: Aaj ke liye kaam khatam!");
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}

/**
 * Customer - Consumer Thread
 * Chai peeta hai
 */
class Customer extends Thread {
    private TeaStall stall;
    
    Customer(TeaStall stall) {
        super("Customer-Thread");
        this.stall = stall;
    }
    
    public void run() {
        try {
            for (int i = 1; i <= 3; i++) {
                stall.drinkTea();
            }
            System.out.println("\nCustomer: Bahut mast chai thi, dhanyavaad!");
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}