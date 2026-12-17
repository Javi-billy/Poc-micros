import numpy as np
import pandas as pd
from sklearn.ensemble import IsolationForest

class MLEngine:
    def __init__(self):
        # Modelo para detección de anomalías basado en cantidad por pedido
        self.fraud_model = IsolationForest(contamination=0.1, random_state=42)
        self._train_initial_fraud_model()
        
        # Histórico en memoria para predicción de demanda
        self.order_history = []

    def _train_initial_fraud_model(self):
        # Datos base normales de cantidades habituales por pedido        
        normal_data = np.array([1, 2, 3, 1, 5, 2, 4, 1, 3, 2, 3, 2, 1, 3, 4]).reshape(-1, 1)                
        self.fraud_model.fit(normal_data)

    def evaluate_fraud(self, cantidad: int) -> bool:
        """Devuelve True si la cantidad del pedido se considera anómala/fraudulenta."""
        features = np.array([[cantidad]])
        prediction = self.fraud_model.predict(features)
        # IsolationForest devuelve -1 para anomalías y 1 para normal
        return bool(prediction[0] == -1)

    def register_order(self, producto: str, cantidad: int):
        self.order_history.append({"producto": producto, "cantidad": cantidad})

    def predict_demand(self, producto: str) -> dict:
        """Calcula una proyección simple basada en la media de pedidos recientes."""
        df = pd.DataFrame(self.order_history)
        if df.empty or producto not in df["producto"].values:
            return {
                "producto": producto,
                "prediccion_proximos_pedidos": 0,
                "estado": "Sin datos suficientes"
            }
        
        prod_df = df[df["producto"] == producto]
        media = prod_df["cantidad"].mean()
        total = prod_df["cantidad"].sum()
        return {
            "producto": producto,
            "pedidos_analizados": int(len(prod_df)),
            "total_vendido": int(total),
            "media_por_pedido": round(float(media), 2),
            "demanda_estimada_siguiente_lote": round(float(media * 5), 0)
        }

ml_engine = MLEngine()
