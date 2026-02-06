/**
 * Advanced Tea Shop Example - Multiple Customers
 * Demonstrates wait() and notifyAll() mechanism
 * 
 * Ek Chaiwala (Producer) - chai banata hai
 * Multiple Customers (Consumers) - chai peete hain
 */
public class TeaShopAdvanced {
    public static void main(String[] args) {
        System.out.println("=== Advanced Chai Ki Dukaan ===");
        System.out.println("Ek Chaiwala aur Teen Customers!\n");
        
        AdvancedTeaStall stall = new AdvancedTeaStall(5); // Maximum 5 cups
        
        // Ek chaiwala
        AdvancedChaiwala chaiwala = new AdvancedChaiwala(stall);
        
        // Teen customers
        AdvancedCustomer customer1 = new AdvancedCustomer(stall, "Ramesh");
        AdvancedCustomer customer2 = new AdvancedCustomer(stall, "Suresh");
        AdvancedCustomer customer3 = new AdvancedCustomer(stall, "Mahesh");
        
        // Start all threads
        chaiwala.start();
        customer1.start();
        customer2.start();
        customer3.start();
        
        // Wait for all to complete
        try {
            chaiwala.join();
            customer1.join();
            customer2.join();
            customer3.join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        
        System.out.println("\n=== Dukaan Band Ho Gayi ===");
        System.out.println("Aaj ka business: " + stall.getTotalTeaMade() + " cups bane!");
    }
}

/**
 * Advanced TeaStall - Can hold multiple cups
 */
class AdvancedTeaStall {
    private int teaCups = 0;
    private final int maxCapacity;
    private int totalTeaMade = 0;
    
    public AdvancedTeaStall(int maxCapacity) {
        this.maxCapacity = maxCapacity;
    }
    
    public synchronized void makeTea() throws InterruptedException {
        while (teaCups >= maxCapacity) {
            System.out.println("Chaiwala: Sab cups bhare hain, ruk jaata hoon (wait)");
            wait(); // Jab tak koi customer chai nahi peeta
        }
        
        System.out.println("Chaiwala: Chai bana raha hoon...");
        Thread.sleep(800); // Chai banane mein time
        teaCups++;
        totalTeaMade++;
        
        System.out.println("Chaiwala: Chai ready! [Available cups: " + teaCups + "/" + maxCapacity + "]");
        notifyAll(); // Sabhi waiting customers ko jaga do
    }
    
    public synchronized void drinkTea(String customerName) throws InterruptedException {
        while (teaCups <= 0) {
            System.out.println(customerName + ": Chai nahi hai, wait kar raha hoon (wait)");
            wait(); // Jab tak chai nahi banti
        }
        
        System.out.println(customerName + ": Chai mil gayi, pee raha hoon...");
        Thread.sleep(1000); // Chai peene mein time
        teaCups--;
        
        System.out.println(customerName + ": Chai khatam! [Remaining cups: " + teaCups + "/" + maxCapacity + "]");
        notifyAll(); // Chaiwala ko jaga do ki cup khali ho gaya
    }
    
    public int getTotalTeaMade() {
        return totalTeaMade;
    }
}

/**
 * Advanced Chaiwala - Continuously makes tea
 */
class AdvancedChaiwala extends Thread {
    private AdvancedTeaStall stall;
    
    AdvancedChaiwala(AdvancedTeaStall stall) {
        super("Chaiwala-Thread");
        this.stall = stall;
    }
    
    public void run() {
        try {
            // Chaiwala 10 cups banayega
            for (int i = 1; i <= 10; i++) {
                stall.makeTea();
                Thread.sleep(200); // Thoda break
            }
            System.out.println("\nChaiwala: Aaj ke liye kaam khatam! 10 cups bana diye!");
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}

/**
 * Advanced Customer - Drinks multiple cups
 */
class AdvancedCustomer extends Thread {
    private AdvancedTeaStall stall;
    private String customerName;
    
    AdvancedCustomer(AdvancedTeaStall stall, String customerName) {
        super(customerName + "-Thread");
        this.stall = stall;
        this.customerName = customerName;
    }
    
    public void run() {
        try {
            // Har customer 3 cups peeyega
            for (int i = 1; i <= 3; i++) {
                System.out.println("\n" + customerName + ": Cup #" + i + " chahiye");
                stall.drinkTea(customerName);
                Thread.sleep(500); // Thoda break
            }
            System.out.println("\n" + customerName + ": Bahut mast chai thi! Dhanyavaad!");
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}

/**
 * Explanation class - Concept samjhane ke liye
 */
class TeaShopExplanation {
    public static void printExplanation() {
        System.out.println("\n=== wait() aur notify() ka concept ===");
        System.out.println();
        System.out.println("1. wait() - Thread ko wait state mein daal deta hai");
        System.out.println("   - Lock release kar deta hai");
        System.out.println("   - Jab tak notify() nahi milta, wait karta hai");
        System.out.println();
        System.out.println("2. notify() - Ek waiting thread ko jaga deta hai");
        System.out.println("   - Random ek thread ko wake up karta hai");
        System.out.println();
        System.out.println("3. notifyAll() - Sabhi waiting threads ko jaga deta hai");
        System.out.println("   - Sabhi threads wake up hote hain");
        System.out.println("   - Phir se condition check karte hain");
        System.out.println();
        System.out.println("4. synchronized - Zaroori hai wait/notify ke liye");
        System.out.println("   - Bina synchronized ke IllegalMonitorStateException");
        System.out.println();
        System.out.println("5. while loop - Hamesha while use karo, if nahi");
        System.out.println("   - Spurious wakeups handle karne ke liye");
        System.out.println("   - Condition dubara check hoti hai");
        System.out.println();
    }
}