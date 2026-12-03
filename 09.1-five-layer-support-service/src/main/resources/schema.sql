CREATE TABLE IF NOT EXISTS support_ticket (
  ticket_id VARCHAR(64) PRIMARY KEY,
  customer_id VARCHAR(64),
  category VARCHAR(32),
  priority VARCHAR(32),
  workflow_status VARCHAR(32),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
