import os
import numpy as np

ENABLE_TRANSFORMER = os.getenv("ENABLE_TRANSFORMER", "true").lower() == "true"
_sentiment = None
_embedder = None

def _load_models():
    global _sentiment, _embedder
    if _sentiment is None:
        from transformers import pipeline
        from sentence_transformers import SentenceTransformer
        _sentiment = pipeline(
            "sentiment-analysis",
            model="distilbert/distilbert-base-uncased-finetuned-sst-2-english"
        )
        _embedder = SentenceTransformer("sentence-transformers/all-MiniLM-L6-v2")

def analyze_ticket(text: str):
    if ENABLE_TRANSFORMER:
        _load_models()
        sentiment = _sentiment(text)[0]
        vector = _embedder.encode(text, normalize_embeddings=True).tolist()
        return {
            "sentiment": sentiment["label"],
            "sentimentScore": round(float(sentiment["score"]), 4),
            "embedding": vector,
            "embeddingModel": "all-MiniLM-L6-v2",
            "analysisMode": "transformer"
        }

    # Explicitly labelled fallback for a fast local smoke test.
    negative_words = {"angry", "upset", "frustrated", "charged", "problem", "failed"}
    tokens = set(text.lower().split())
    sentiment = "NEGATIVE" if tokens.intersection(negative_words) else "NEUTRAL"
    vector = np.zeros(8, dtype=float)
    for i, token in enumerate(sorted(tokens)[:8]):
        vector[i] = (sum(ord(c) for c in token) % 101) / 101.0
    return {
        "sentiment": sentiment,
        "sentimentScore": 0.60,
        "embedding": vector.tolist(),
        "embeddingModel": "demo-fallback-not-a-neural-model",
        "analysisMode": "fallback"
    }
