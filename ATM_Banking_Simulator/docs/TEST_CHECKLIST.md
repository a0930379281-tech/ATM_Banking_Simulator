# Test checklist — record actual results after running

| Test | Expected | Actual result / screenshot |
|---|---|---|
| Valid login | Dashboard opens | Pending local execution |
| Invalid PIN | Denied without revealing details | Pending |
| Deposit 50.00 | Balance +50 and history row | Pending |
| Withdraw 20.00 | Balance -20 and history row | Pending |
| Insufficient funds | Rejected, balance unchanged | Pending |
| 0, negative, malformed, 3 decimals | Validation error | Pending |
| MySQL unavailable | Friendly error, responsive UI | Pending |
| Concurrent withdrawals | At most one succeeds, no negative balance | Pending |
| Refresh history | Newest transaction shown first | Pending |

Do not mark tests as passed until they have actually been executed.
