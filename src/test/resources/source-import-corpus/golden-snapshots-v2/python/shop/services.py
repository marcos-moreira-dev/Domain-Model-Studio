from typing import Protocol, TypeVar
from .models import User

T = TypeVar("T")

class Repository(Protocol[T]):
    def get(self, identifier: str) -> T: ...

class UserService:
    owner: User
