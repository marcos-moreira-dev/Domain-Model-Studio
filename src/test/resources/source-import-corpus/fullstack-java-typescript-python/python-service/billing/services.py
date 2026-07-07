from .repositories import BillingRepository

class BillingService:
    def __init__(self, repository: BillingRepository):
        self.repository = repository

    def charge(self, invoice_id: str) -> None:
        self.repository.save(invoice_id)

class OrderService:
    """Deliberate simple-name collision with the Java OrderService."""
    pass
