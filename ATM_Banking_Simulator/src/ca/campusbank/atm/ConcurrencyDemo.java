package ca.campusbank.atm;
import java.math.BigDecimal;
import java.util.concurrent.*;
/** Two simultaneous withdrawals against the same account. Run separately from the JavaFX app. */
public class ConcurrencyDemo {
 public static void main(String[] args)throws Exception{
  int id=Integer.parseInt(args.length>0?args[0]:"1");AtmService atm=new AtmService();
  BigDecimal start=atm.balance(id);BigDecimal amount=start.multiply(new BigDecimal("0.75")).setScale(2,java.math.RoundingMode.HALF_UP);
  System.out.println("Starting balance: "+start+"; each of two withdrawals: "+amount);
  CountDownLatch gate=new CountDownLatch(1);ExecutorService pool=Executors.newFixedThreadPool(2);
  try{
   Callable<String> request=()->{gate.await();try{return "SUCCESS, balance="+atm.change(id,amount,true);}catch(Exception ex){return "REJECTED: "+ex.getMessage();}};
   Future<String> first=pool.submit(request),second=pool.submit(request);gate.countDown();
   System.out.println("Request 1: "+first.get());System.out.println("Request 2: "+second.get());
   System.out.println("Final balance: "+atm.balance(id));
  }finally{pool.shutdown();}
 }
}
