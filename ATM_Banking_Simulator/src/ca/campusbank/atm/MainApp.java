package ca.campusbank.atm;
import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Consumer;
public class MainApp extends Application {
 private final AtmService service=new AtmService();private Stage stage;private Label status=new Label("Ready");private ProgressIndicator progress=new ProgressIndicator();private AtmService.Account account;
 private final String blue="-fx-background-color:#12365b;-fx-text-fill:white;-fx-font-weight:bold;";
 @Override public void start(Stage s){stage=s;stage.setTitle("Campus Bank | ATM Simulator");showLogin();stage.show();}
 private VBox base(String title){Label heading=new Label(title);heading.setStyle("-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:#12365b;");progress.setPrefSize(22,22);progress.setVisible(false);VBox root=new VBox(15,heading);root.setPadding(new Insets(24));root.setStyle("-fx-background-color:#f4f7fb;");return root;}
 private void scene(VBox root,int width,int height){root.getChildren().addAll(new Separator(),new HBox(10,progress,status));stage.setScene(new Scene(root,width,height));}
 private <T> void run(Task<T> task,Button... buttons){progress.setVisible(true);status.setText("Processing...");for(Button b:buttons)b.setDisable(true);
  task.setOnSucceeded(e->{progress.setVisible(false);for(Button b:buttons)b.setDisable(false);status.setText("Successful");});
  task.setOnFailed(e->{progress.setVisible(false);for(Button b:buttons)b.setDisable(false);Throwable err=task.getException();status.setText("Failed: "+(err instanceof java.sql.SQLException?"Database unavailable or query failed.":err.getMessage()));});
  Thread worker=new Thread(task,"atm-db-worker");worker.setDaemon(true);worker.start();
 }
 private void showLogin(){account=null;status=new Label("Enter fictional test credentials.");VBox root=base("Campus Bank — Login");TextField number=new TextField();number.setPromptText("Account number");PasswordField pin=new PasswordField();pin.setPromptText("PIN");Button login=new Button("Login");login.setStyle(blue);login.setMaxWidth(Double.MAX_VALUE);
  login.setOnAction(e->{if(number.getText().isBlank()||pin.getText().isBlank()){status.setText("Enter account number and PIN.");return;}
   Task<AtmService.Account> t=new Task<>(){protected AtmService.Account call()throws Exception{return service.login(number.getText().trim(),pin.getText());}};
   run(t,login);t.setOnSucceeded(ev->{progress.setVisible(false);account=t.getValue();showDashboard();});
  });root.getChildren().addAll(new Label("Account Number"),number,new Label("PIN"),pin,login);scene(root,460,370);
 }
 private void showDashboard(){status=new Label("Ready");VBox root=base("Campus Bank — Dashboard");Label owner=new Label("Welcome, "+account.name()+" | Account: ****"+account.number().substring(Math.max(0,account.number().length()-4)));Label balance=new Label("Balance: loading...");balance.setStyle("-fx-font-size:21px;-fx-font-weight:bold;");TextField amount=new TextField();amount.setPromptText("Amount, e.g. 50.00");Button deposit=new Button("Deposit"),withdraw=new Button("Withdraw"),refresh=new Button("Refresh Balance"),history=new Button("Transaction History"),logout=new Button("Logout");deposit.setStyle(blue);withdraw.setStyle(blue);
  Runnable load=()->{Task<BigDecimal> t=new Task<>(){protected BigDecimal call()throws Exception{return service.balance(account.id());}};run(t,refresh);t.setOnSucceeded(ev->{progress.setVisible(false);balance.setText("Balance: $"+t.getValue().toPlainString());status.setText("Balance refreshed.");});};
  deposit.setOnAction(e->operate(amount,balance,false,deposit,withdraw));withdraw.setOnAction(e->operate(amount,balance,true,deposit,withdraw));refresh.setOnAction(e->load.run());history.setOnAction(e->showHistory());logout.setOnAction(e->showLogin());
  HBox actions=new HBox(10,deposit,withdraw);HBox nav=new HBox(10,refresh,history,logout);root.getChildren().addAll(owner,balance,new Label("Transaction Amount (CAD)"),amount,actions,nav);scene(root,680,340);load.run();
 }
 private void operate(TextField amount,Label balance,boolean withdrawal,Button deposit,Button withdraw){BigDecimal value;
  try{value=AtmService.parseAmount(amount.getText());}catch(IllegalArgumentException ex){status.setText(ex.getMessage());return;}
  Task<BigDecimal> t=new Task<>(){protected BigDecimal call()throws Exception{return service.change(account.id(),value,withdrawal);}};run(t,deposit,withdraw);
  t.setOnSucceeded(e->{progress.setVisible(false);deposit.setDisable(false);withdraw.setDisable(false);balance.setText("Balance: $"+t.getValue().toPlainString());status.setText((withdrawal?"Withdrawal":"Deposit")+" successful: $"+value);amount.clear();});
 }
 private void showHistory(){status=new Label("Loading history...");VBox root=base("Transaction History");TableView<AtmService.Entry> table=new TableView<>();
  TableColumn<AtmService.Entry,Long> id=new TableColumn<>("ID");id.setCellValueFactory(x->new ReadOnlyObjectWrapper<>(x.getValue().id()));
  TableColumn<AtmService.Entry,String> time=new TableColumn<>("Date / Time");time.setCellValueFactory(x->new ReadOnlyObjectWrapper<>(x.getValue().time().toString()));
  TableColumn<AtmService.Entry,String> type=new TableColumn<>("Type");type.setCellValueFactory(x->new ReadOnlyObjectWrapper<>(x.getValue().type()));
  TableColumn<AtmService.Entry,String> amt=new TableColumn<>("Amount");amt.setCellValueFactory(x->new ReadOnlyObjectWrapper<>(x.getValue().amount().toPlainString()));
  TableColumn<AtmService.Entry,String> after=new TableColumn<>("Balance After");after.setCellValueFactory(x->new ReadOnlyObjectWrapper<>(x.getValue().after().toPlainString()));
  table.getColumns().addAll(id,time,type,amt,after);table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
  Button reload=new Button("Refresh History"),back=new Button("Back to Dashboard");back.setOnAction(e->showDashboard());Runnable load=()->{
   Task<List<AtmService.Entry>> t=new Task<>(){protected List<AtmService.Entry> call()throws Exception{return service.history(account.id());}};run(t,reload);
   t.setOnSucceeded(e->{progress.setVisible(false);reload.setDisable(false);table.getItems().setAll(t.getValue());status.setText("Loaded "+t.getValue().size()+" transactions.");});};
  reload.setOnAction(e->load.run());root.getChildren().addAll(table,new HBox(10,reload,back));scene(root,800,510);load.run();
 }
 public static void main(String[] args){launch(args);}
}
