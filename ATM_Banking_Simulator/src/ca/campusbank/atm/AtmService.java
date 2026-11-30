package ca.campusbank.atm;
import java.math.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.sql.*;
import java.util.*;
public class AtmService {
 public record Account(int id,String number,String name,BigDecimal balance) {}
 public record Entry(long id,Timestamp time,String type,BigDecimal amount,BigDecimal after) {}
 public static String sha256(String pin) {
  try { byte[] hash=MessageDigest.getInstance("SHA-256").digest(pin.getBytes(StandardCharsets.UTF_8));
   return HexFormat.of().formatHex(hash); } catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
 }
 public Account login(String number,String pin) throws SQLException {
  String sql="SELECT account_id,account_number,customer_name,balance,pin_hash FROM accounts WHERE account_number=?";
  try(Connection c=Database.connect();PreparedStatement ps=c.prepareStatement(sql)){
   ps.setString(1,number);
   try(ResultSet rs=ps.executeQuery()){
    if(rs.next() && MessageDigest.isEqual(rs.getString("pin_hash").getBytes(StandardCharsets.UTF_8),sha256(pin).getBytes(StandardCharsets.UTF_8)))
     return new Account(rs.getInt("account_id"),rs.getString("account_number"),rs.getString("customer_name"),rs.getBigDecimal("balance"));
   }
  }
  throw new IllegalArgumentException("Invalid account number or PIN.");
 }
 public BigDecimal balance(int id) throws SQLException {
  try(Connection c=Database.connect();PreparedStatement ps=c.prepareStatement("SELECT balance FROM accounts WHERE account_id=?")){
   ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){
    if(!rs.next())throw new IllegalArgumentException("Account not found.");return rs.getBigDecimal(1);
   }
  }
 }
 public static BigDecimal parseAmount(String value){
  try {BigDecimal amount=new BigDecimal(value.trim());if(amount.signum()<=0 || amount.scale()>2 || amount.compareTo(new BigDecimal("9999999999.99"))>0)throw new NumberFormatException();return amount.setScale(2);}
  catch(Exception ex){throw new IllegalArgumentException("Enter a positive amount with at most two decimal places.");}
 }
 public BigDecimal change(int id,BigDecimal amount,boolean withdraw) throws SQLException {
  if(amount==null||amount.signum()<=0||amount.scale()>2)throw new IllegalArgumentException("Invalid amount.");
  try(Connection c=Database.connect()){
   c.setAutoCommit(false);
   try {
    BigDecimal before;
    try(PreparedStatement ps=c.prepareStatement("SELECT balance FROM accounts WHERE account_id=? FOR UPDATE")){
     ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){
      if(!rs.next())throw new IllegalArgumentException("Account not found.");before=rs.getBigDecimal(1);
     }
    }
    if(withdraw && before.compareTo(amount)<0)throw new IllegalArgumentException("Insufficient funds.");
    BigDecimal after=withdraw?before.subtract(amount):before.add(amount);
    if(after.compareTo(new BigDecimal("9999999999.99"))>0)throw new IllegalArgumentException("Account balance limit exceeded.");
    try(PreparedStatement ps=c.prepareStatement("UPDATE accounts SET balance=? WHERE account_id=?")){
     ps.setBigDecimal(1,after);ps.setInt(2,id);if(ps.executeUpdate()!=1)throw new SQLException("Account update failed.");
    }
    try(PreparedStatement ps=c.prepareStatement("INSERT INTO transactions(account_id,transaction_type,amount,balance_after) VALUES(?,?,?,?)")){
     ps.setInt(1,id);ps.setString(2,withdraw?"WITHDRAWAL":"DEPOSIT");ps.setBigDecimal(3,amount);ps.setBigDecimal(4,after);ps.executeUpdate();
    }
    c.commit();return after;
   }catch(SQLException|RuntimeException ex){try{c.rollback();}catch(SQLException rollback){ex.addSuppressed(rollback);}throw ex;}
   finally{c.setAutoCommit(true);}
  }
 }
 public List<Entry> history(int id) throws SQLException {
  List<Entry> result=new ArrayList<>();
  try(Connection c=Database.connect();PreparedStatement ps=c.prepareStatement("SELECT transaction_id,transaction_time,transaction_type,amount,balance_after FROM transactions WHERE account_id=? ORDER BY transaction_time DESC,transaction_id DESC")){
   ps.setInt(1,id);try(ResultSet rs=ps.executeQuery()){
    while(rs.next())result.add(new Entry(rs.getLong(1),rs.getTimestamp(2),rs.getString(3),rs.getBigDecimal(4),rs.getBigDecimal(5)));
   }
  }return result;
 }
}
