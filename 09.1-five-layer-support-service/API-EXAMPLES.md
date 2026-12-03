# API Examples

## Resolve a customer support ticket

```bash
curl -X POST http://localhost:8080/api/support/resolve ^
-H "Content-Type: application/json" ^
-d "{\"customerId\":\"C1001\",\"subscriptionId\":\"SUB1001\",\"ticket\":\"I was charged twice for my subscription. Please refund the duplicate payment.\",\"refundAmount\":4999}"
```

## Ask an agent to investigate billing with a tool

```bash
curl -X POST http://localhost:8080/api/agent/billing-investigation ^
-H "Content-Type: application/json" ^
-d "{\"customerId\":\"C1001\",\"subscriptionId\":\"SUB1001\",\"question\":\"Please investigate a possible duplicate payment.\"}"
```

## Retrieve policy knowledge

```bash
curl -G "http://localhost:8080/api/support/knowledge" --data-urlencode "question=refund policy for duplicate payment"
```
