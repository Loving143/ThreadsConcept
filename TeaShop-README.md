# Tea Shop Example - wait() aur notify() ka Concept

## Overview
Yeh example Producer-Consumer pattern ko demonstrate karta hai using wait() aur notify() methods.

## Files

### 1. TeaShop.java (Basic Version)
**Simple example with:**
- 1 Chaiwala (Producer)
- 1 Customer (Consumer)
- 3 rounds of chai banane aur peene ka

**Concept:**
- Chaiwala chai banata hai aur customer ko notify karta hai
- Customer chai peeta hai aur chaiwala ko notify karta hai
- Dono ek dusre ka wait karte hain

### 2. TeaShopAdvanced.java (Advanced Version)
**Complex example with:**
- 1 Chaiwala (Producer)
- 3 Customers (Multiple Consumers)
- 5 cups ki capacity
- 10 total cups production

**Concept:**
- Multiple customers ek saath chai ke liye wait kar sakte hain
- notifyAll() use hota hai sabhi waiting threads ko jagane ke liye
- Capacity management - jab cups full hain, chaiwala wait karta hai

## Key Concepts Explained

### 1. wait() Method
```java
wait(); // Current thread ko wait state mein daal do
```
- Thread apna lock release kar deta hai
- Jab tak notify() nahi milta, wait karta hai
- Hamesha synchronized block/method ke andar use karo

### 2. notify() Method
```java
notify(); // Ek waiting thread ko jaga do
```
- Random ek waiting thread ko wake up karta hai
- Lock release nahi karta immediately
- Synchronized block khatam hone par lock release hota hai

### 3. notifyAll() Method
```java
notifyAll(); // Sabhi waiting threads ko jaga do
```
- Sabhi waiting threads wake up hote hain
- Phir se condition check karte hain (while loop)
- Multiple consumers ke liye better hai

### 4. synchronized Keyword
```java
public synchronized void makeTea() { }
```
- wait/notify ke liye zaroori hai
- Bina synchronized ke IllegalMonitorStateException aayega
- Ek time par ek hi thread method execute kar sakta hai

### 5. while Loop (Not if)
```java
while (!isTeaReady) {
    wait(); // Hamesha while use karo
}
```
**Kyun while, if nahi?**
- Spurious wakeups handle karne ke liye
- Thread wake up hone ke baad condition dubara check hoti hai
- Multiple threads ke case mein safe hai

## Execution Flow

### Basic TeaShop Flow:
```
1. Customer start hota hai → chai nahi hai → wait()
2. Chaiwala start hota hai → chai banata hai → notify()
3. Customer wake up → chai peeta hai → notify()
4. Chaiwala wake up → phir se chai banata hai
5. Repeat...
```

### Advanced TeaShop Flow:
```
1. Multiple customers start → sab wait kar rahe hain
2. Chaiwala chai banata hai → notifyAll()
3. Ek customer chai leta hai → baaki phir wait
4. Customer chai khatam → notifyAll()
5. Chaiwala aur customers dono wake up
6. Condition check → jo eligible hai wo proceed karta hai
```

## Real-World Analogy

### Tea Shop = Shared Resource
- TeaStall class = Chai ki dukaan
- isTeaReady / teaCups = Available chai

### Chaiwala = Producer
- Chai banata hai (produce)
- Jab cups full hain, wait karta hai
- Chai ready hone par customers ko notify karta hai

### Customer = Consumer
- Chai peeta hai (consume)
- Jab chai nahi hai, wait karta hai
- Chai khatam hone par chaiwala ko notify karta hai

## Common Mistakes to Avoid

### ❌ Wrong: Using if instead of while
```java
if (!isTeaReady) {
    wait(); // Galat!
}
```

### ✅ Correct: Using while
```java
while (!isTeaReady) {
    wait(); // Sahi!
}
```

### ❌ Wrong: Calling wait without synchronized
```java
public void makeTea() {
    wait(); // IllegalMonitorStateException!
}
```

### ✅ Correct: With synchronized
```java
public synchronized void makeTea() {
    wait(); // Sahi!
}
```

### ❌ Wrong: Using notify when multiple consumers
```java
notify(); // Sirf ek thread wake up hoga
```

### ✅ Correct: Using notifyAll
```java
notifyAll(); // Sabhi threads wake up honge
```

## Running the Examples

### Basic Version:
```bash
javac TeaShop.java
java TeaShop
```

### Advanced Version:
```bash
javac TeaShopAdvanced.java
java TeaShopAdvanced
```

## Output Explanation

### Basic Output:
```
Customer: Chai nahi bani, wait kar raha hoon (wait)
  ↓ Customer wait state mein
  
Chaiwala: Chai bana raha hoon...
  ↓ Chaiwala chai bana raha hai
  
Chaiwala: Chai ready hai, peelo!
  ↓ notify() call → Customer wake up
  
Customer: Chai pee raha hoon...
  ↓ Customer chai pee raha hai
  
Customer: Chai khatam, aur bana do!
  ↓ notify() call → Chaiwala wake up
```

### Advanced Output:
```
Multiple customers wait kar rahe hain
  ↓
Chaiwala chai banata hai
  ↓
notifyAll() → Sabhi customers wake up
  ↓
Ek customer chai leta hai (jo pehle lock acquire kare)
  ↓
Baaki customers phir wait
  ↓
Process repeat
```

## Key Takeaways

1. **wait()** - Thread ko sleep state mein daal do, lock release kar do
2. **notify()** - Ek waiting thread ko jaga do
3. **notifyAll()** - Sabhi waiting threads ko jaga do
4. **synchronized** - wait/notify ke liye zaroori
5. **while loop** - Hamesha while use karo, if nahi
6. **Producer-Consumer** - Classic threading pattern
7. **Thread coordination** - Threads ek dusre ke saath coordinate karte hain

## Benefits of This Pattern

✅ **Thread Safety** - Synchronized access to shared resource
✅ **Coordination** - Threads properly coordinate with each other
✅ **Efficiency** - No busy waiting (CPU waste nahi hota)
✅ **Scalability** - Multiple producers/consumers support
✅ **Real-world** - Actual applications mein use hota hai

## Real-World Applications

1. **Message Queues** - Producer messages dalta hai, consumer consume karta hai
2. **Thread Pools** - Tasks queue mein jaate hain, workers execute karte hain
3. **Buffer Management** - Data buffers ko manage karna
4. **Event Handling** - Events produce aur consume hote hain
5. **Resource Pooling** - Database connections, thread pools, etc.

## Next Steps

1. Run both examples aur output dekho
2. Code ko modify karke experiment karo
3. More customers ya different capacity try karo
4. Timing change karke dekho kya hota hai
5. Documentation mein diye gaye concepts ko practice karo

---

**Happy Threading! ☕**