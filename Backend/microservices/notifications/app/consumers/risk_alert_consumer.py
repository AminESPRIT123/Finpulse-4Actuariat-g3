import json
import os
from datetime import datetime, timezone

import aio_pika

from app.repositories.notification_repository import NotificationRepository

EXCHANGE = "finpulse.events"
DLX = "finpulse.dlx"
DLQ = "finpulse.dlq"
QUEUE = "notifications.alert-events"
ROUTING_KEY = "risk.alert.created"

RABBITMQ_URL = os.getenv(
    "RABBITMQ_URL",
    "amqp://guest:guest@localhost:5672/"
)

repository = NotificationRepository()


async def handle_risk_alert(message: aio_pika.IncomingMessage):
    async with message.process(requeue=False):
        event = json.loads(message.body.decode("utf-8"))

        detected_at = event.get("detectedAt")
        if detected_at:
            detected_at = datetime.fromisoformat(
                detected_at.replace("Z", "+00:00")
            )
        else:
            detected_at = datetime.now(timezone.utc)

        notification = {
            "eventId": event["eventId"],
            "companyId": str(event["companyId"]),
            "alertId": str(event["alertId"]),
            "type": event["type"],
            "title": f"Alerte de risque : {event['type']}",
            "message": event["message"],
            "severity": event["severity"],
            "createdAt": detected_at,
        }

        await repository.create(notification)

        print(
            f"Notification créée pour l'alerte {event['alertId']}"
        )


async def start_notification_consumer():
    connection = await aio_pika.connect_robust(RABBITMQ_URL)
    channel = await connection.channel()

    exchange = await channel.declare_exchange(
        EXCHANGE,
        aio_pika.ExchangeType.TOPIC,
        durable=True
    )

    dlx = await channel.declare_exchange(
        DLX,
        aio_pika.ExchangeType.FANOUT,
        durable=True
    )

    dlq = await channel.declare_queue(DLQ, durable=True)
    await dlq.bind(dlx)

    queue = await channel.declare_queue(
        QUEUE,
        durable=True,
        arguments={"x-dead-letter-exchange": DLX}
    )

    await queue.bind(exchange, routing_key=ROUTING_KEY)
    await queue.consume(handle_risk_alert)

    print("Consumer Notification connecté à RabbitMQ")

    return connection