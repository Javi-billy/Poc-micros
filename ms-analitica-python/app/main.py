import os
from contextlib import asynccontextmanager
from fastapi import FastAPI
from app.kafka_consumer import start_kafka_consumer
from app.ml_engine import ml_engine

@asynccontextmanager
async def lifespan(app: FastAPI):
    kafka_url = os.getenv("KAFKA_BOOTSTRAP_SERVERS", "kafka:29092")
    sr_url = os.getenv("SCHEMA_REGISTRY_URL", "http://schema-registry:8085")
    start_kafka_consumer(kafka_url, sr_url)
    yield

app = FastAPI(title="MS Analítica IA (Python)", lifespan=lifespan)

@app.get("/api/analytics/health")
def health():
    return {"status": "UP", "service": "ms-analitica-python"}

@app.get("/api/analytics/demand/{producto_id}")
def get_demand_prediction(producto_id: str):
    return ml_engine.predict_demand(producto_id)
