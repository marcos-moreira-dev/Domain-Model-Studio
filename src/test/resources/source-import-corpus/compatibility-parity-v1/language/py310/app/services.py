from .models import Customer
class CustomerService:
    def __init__(self, customer: Customer):
        self.customer = customer
