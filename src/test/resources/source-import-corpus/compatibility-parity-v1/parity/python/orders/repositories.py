from typing import Protocol
from .models import Order
class OrderRepository(Protocol):
    def save(self, order: Order) -> None: ...
