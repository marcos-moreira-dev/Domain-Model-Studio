from fastapi import APIRouter
router = APIRouter(prefix="/api/orders")
@router.get("/{id}")
async def find_order(id: int) -> dict:
    return {"id": id}
