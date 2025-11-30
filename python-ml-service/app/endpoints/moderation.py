from fastapi import APIRouter

router = APIRouter()

@router.post("/text")
async def moderate_text():
    return {"status": "ok", "message": "dummy moderation"}
