from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.ensemble import RandomForestClassifier
from sklearn.pipeline import Pipeline

TRAINING_TEXT = [
    "charged twice for subscription", "duplicate payment refund",
    "money deducted two times", "payment taken twice",
    "cannot login to my account", "password reset is not working",
    "application login failed", "order delivery delayed",
    "package not delivered", "where is my order",
    "account hacked urgently", "unauthorized account access",
    "app crashes on startup", "screen is blank"
]
CATEGORIES = [
    "BILLING", "BILLING", "BILLING", "BILLING",
    "TECHNICAL", "TECHNICAL", "TECHNICAL",
    "ORDER", "ORDER", "ORDER",
    "SECURITY", "SECURITY", "TECHNICAL", "TECHNICAL"
]
PRIORITIES = [
    "HIGH", "HIGH", "HIGH", "HIGH",
    "MEDIUM", "MEDIUM", "MEDIUM",
    "LOW", "LOW", "LOW",
    "CRITICAL", "CRITICAL", "MEDIUM", "MEDIUM"
]

category_model = Pipeline([
    ("tfidf", TfidfVectorizer(ngram_range=(1, 2))),
    ("rf", RandomForestClassifier(n_estimators=150, random_state=42))
])
priority_model = Pipeline([
    ("tfidf", TfidfVectorizer(ngram_range=(1, 2))),
    ("rf", RandomForestClassifier(n_estimators=150, random_state=42))
])
category_model.fit(TRAINING_TEXT, CATEGORIES)
priority_model.fit(TRAINING_TEXT, PRIORITIES)

def classify_ticket(text: str):
    category = category_model.predict([text])[0]
    priority = priority_model.predict([text])[0]
    confidence = float(max(category_model.predict_proba([text])[0]))
    return {
        "category": category,
        "priority": priority,
        "confidence": round(confidence, 3),
        "model": "RandomForest + TF-IDF",
        "trainingData": "small illustrative in-memory dataset"
    }
