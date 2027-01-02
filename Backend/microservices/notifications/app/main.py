
import os
from contextlib import asynccontextmanager

from fastapi import FastAPI
from py_eureka_client import eureka_client
from prometheus_fastapi_instrumentator import Instrumentator

from app.controllers.notification_controller import router
from app.consumers.risk_alert_consumer import start_notification_consumer


EUREKA_SERVER = os.getenv(
    "EUREKA_SERVER",
    "http://localhost:8761/eureka"
)

SERVICE_HOST = os.getenv("SERVICE_HOST", "localhost")
SERVICE_PORT = int(os.getenv("SERVICE_PORT", "8088"))


@asynccontextmanager
async def lifespan(app: FastAPI):
    rabbit_connection = None

    try:
        # Connexion et démarrage du consommateur RabbitMQ
        rabbit_connection = await start_notification_consumer()

        print("Consumer Notification connecté à RabbitMQ")

        # Enregistrement dans Eureka
        await eureka_client.init_async(
            eureka_server=EUREKA_SERVER,
            app_name="NOTIFICATIONS",
            instance_host=SERVICE_HOST,
            instance_port=SERVICE_PORT,
            renewal_interval_in_secs=30
        )

        print("NOTIFICATIONS enregistré dans Eureka")

        yield

    finally:
        # Fermeture RabbitMQ
        if rabbit_connection is not None:
            await rabbit_connection.close()
            print("Connexion RabbitMQ fermée")

        await eureka_client.stop_async()
        print("NOTIFICATIONS désenregistré de Eureka")


app = FastAPI(
    title="FINPULSE - Notifications Service",
    description="Microservice de gestion des notifications",
    version="1.0.0",
    lifespan=lifespan
)

app.include_router(router)
Instrumentator().instrument(app).expose(app) #Cette ligne compte les requêtes, mesure leur durée et publie le tout sur /metrics


@app.get("/")
async def root():
    return {
        "service": "NOTIFICATIONS",
        "message": "Microservice Notifications opérationnel",
        "status": "UP"
    }


@app.get("/health")
async def health_check():
    return {
        "service": "NOTIFICATIONS",
        "status": "UP"
    }
