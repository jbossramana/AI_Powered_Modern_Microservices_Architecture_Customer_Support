from fastapi import FastAPI
from pydantic import BaseModel
from ml_classifier import classify_ticket
from deep_learning import analyze_ticket

app = FastAPI(title="Customer Support ML and DL Service")

class TicketRequest(BaseModel):
    ticketText: str

@app.get("/health")
def health():
    return {"status": "UP", "service": "ml-dl-service"}

@app.post("/ml/classify")
def classify(request: TicketRequest):
    return classify_ticket(request.ticketText)

@app.post("/dl/analyze")
def analyze(request: TicketRequest):
    return analyze_ticket(request.ticketText)
