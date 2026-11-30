# ATM Banking Simulator — Technical Explanation

## Overview
I developed a fictional Campus Bank ATM desktop application using JavaFX, Java threads, JDBC and MySQL. A customer logs in with a test account and PIN, views the current balance, deposits or withdraws funds, refreshes the balance, and reviews transaction history. The interface uses validation messages to help the user correct invalid input.

## Threads and a responsive interface
In `MainApp`, each login, balance refresh, deposit, withdrawal and history lookup is executed in a JavaFX `Task` running on a separate daemon `Thread`. Database access may be slow or fail, so executing JDBC queries directly inside button handlers would freeze the JavaFX Application Thread. While a task is running, the application displays “Processing...” and a progress indicator. Relevant buttons are disabled to avoid accidental repeated submissions. When the task finishes, its `setOnSucceeded` or `setOnFailed` handler updates the interface safely on the JavaFX Application Thread. Errors are shown as readable status messages rather than crashing the window.

## JDBC and transaction safety
`Database` opens MySQL connections using JDBC. `AtmService` uses `PreparedStatement` parameters to avoid building SQL from user input and `try-with-resources` to close connections, statements and result sets. Money is represented by `BigDecimal` rather than floating-point numbers. The amount validator rejects zero, negative numbers, malformed values and more than two decimal places. A login uses fictional account records and compares a hash of the entered PIN against the stored hash.

For deposits and withdrawals, the service disables auto-commit, reads the account balance with `SELECT ... FOR UPDATE`, checks sufficient funds, updates the account balance and inserts a history row, then commits. If a step fails, it rolls back the transaction. This ensures that the new balance and history record are saved together or not at all. The InnoDB row lock is necessary because two sessions could otherwise read the same old balance and both approve withdrawals that collectively exceed it.

## Concurrency demonstration and evidence
`ConcurrencyDemo` uses an executor with two worker threads and a `CountDownLatch` to start two withdrawal attempts at nearly the same time. Each request tries to withdraw 75% of the same account’s starting balance, so their combined total exceeds the balance. With row locking, only the first valid request succeeds and the second receives an insufficient-funds error. The final balance remains nonnegative. The console prints the starting balance, both requests and the final balance. For submission, I will capture a real screenshot of this output, verify the final balance in MySQL and include the five required application screenshots.

## Reflection
A raw `Thread` can run background work, but JavaFX `Task` adds observable state and convenient success/failure handlers. JavaFX controls must only be changed from the application thread because the scene graph is not thread-safe. `PreparedStatement` handles SQL parameters safely, while try-with-resources prevents leaked JDBC resources. Committing the balance update and history insert together keeps the financial record consistent. Row locking prevents competing withdrawals from using an outdated balance.
