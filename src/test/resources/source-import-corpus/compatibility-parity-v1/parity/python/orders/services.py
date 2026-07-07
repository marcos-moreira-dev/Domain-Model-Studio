from .models import Order
from .repositories import OrderRepository
class OrderService:
    def __init__(self, repository: OrderRepository):
        self.repository = repository
    def save(self, order: Order) -> None:
        self.repository.save(order)
