import os
import time
import threading
import logging
import requests
from confluent_kafka import Consumer
from confluent_kafka.serialization import SerializationContext, MessageField
from confluent_kafka.schema_registry import SchemaRegistryClient
from confluent_kafka.schema_registry.avro import AvroDeserializer
from app.ml_engine import ml_engine

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("KafkaAvroConsumer")

def cancel_fraudulent_order(pedido_id: str, ms_pedidos_url: str):
    """Llama a ms-pedidos para cancelar el pedido y activar la compensación de stock."""
    try:
        # Breve pausa para permitir que la Saga inicial confirme el pedido antes de compensarlo
        time.sleep(2)
        url = f"{ms_pedidos_url}/api/orders/{pedido_id}"
        response = requests.put(url, timeout=5)
        
        if response.status_code in (200, 204):
            logger.info(f"🛡️ [SAGA COMPENSADA] Pedido fraudulento {pedido_id} cancelado automáticamente.")
        else:
            logger.warning(
                f"⚠️ No se pudo cancelar el pedido {pedido_id} (Status: {response.status_code} - {response.text})"
            )
    except Exception as e:
        logger.error(f"❌ Error llamando a ms-pedidos para cancelar {pedido_id}: {e}")

def start_kafka_consumer(bootstrap_servers: str, schema_registry_url: str):
    ms_pedidos_url = os.getenv("MS_PEDIDOS_URL", "http://ms-pedidos:8083")

    def consume_loop():
        sr_client = SchemaRegistryClient({'url': schema_registry_url})
        avro_deserializer = AvroDeserializer(sr_client)

        consumer_conf = {
            'bootstrap.servers': bootstrap_servers,
            'group.id': 'ms-analitica-python-group',
            'auto.offset.reset': 'latest'  # Importante: 'latest' para no cancelar pedidos antiguos al reiniciar
        }
        consumer = Consumer(consumer_conf)
        consumer.subscribe(['pedidos-avro-topic'])

        logger.info("Suscrito a pedidos-avro-topic escuchando eventos PedidoAvro...")

        try:
            while True:
                try:
                    msg = consumer.poll(1.0)
                    if msg is None:
                        continue
                    if msg.error():
                        logger.error(f"Error en Kafka: {msg.error()}")
                        continue

                    pedido = avro_deserializer(
                        msg.value(),
                        SerializationContext(msg.topic(), MessageField.VALUE)
                    )

                    if pedido:
                        pedido_id = pedido.get('id', 'N/A')
                        producto = pedido.get('producto', 'UNKNOWN')
                        cantidad = int(pedido.get('cantidad', 1))

                        is_fraud = ml_engine.evaluate_fraud(cantidad)
                        ml_engine.register_order(producto, cantidad)

                        if is_fraud:
                            logger.warning(
                                f"🚨 [ALERTA FRAUDE] Pedido {pedido_id} | Producto: {producto} | Cantidad anómala: {cantidad}"
                            )
                            # Ejecutamos la cancelación en otro hilo para no bloquear el consumidor de Kafka
                            threading.Thread(
                                target=cancel_fraudulent_order,
                                args=(pedido_id, ms_pedidos_url),
                                daemon=True
                            ).start()
                        else:
                            logger.info(
                                f"✅ [PEDIDO OK] Pedido {pedido_id} | Producto: {producto} | Cantidad: {cantidad}"
                            )

                except Exception as e:
                    logger.warning(f"Esperando conexión con Kafka / Schema Registry... Reintentando en 5s ({e})")
                    time.sleep(5)
        finally:
            consumer.close()

    thread = threading.Thread(target=consume_loop, daemon=True)
    thread.start()
