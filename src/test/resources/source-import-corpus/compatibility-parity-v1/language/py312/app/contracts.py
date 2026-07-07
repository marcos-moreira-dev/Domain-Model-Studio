from typing import Protocol, TypeVar
T = TypeVar("T")
class Repository(Protocol[T]):
    def save(self, value: T) -> None: ...
class Order: pass
