package ca.campusbank.atm;
import java.sql.*;
public final class Database {
 private Database() {}
 public static Connection connect() throws SQLException {
  String url=System.getenv().getOrDefault("ATM_DB_URL","jdbc:mysql://localhost:3306/campus_atm_db?useSSL=false&serverTimezone=UTC");
  String user=System.getenv().getOrDefault("ATM_DB_USER","root");
  String pass=System.getenv().getOrDefault("ATM_DB_PASSWORD","");
  return DriverManager.getConnection(url,user,pass);
 }
}
