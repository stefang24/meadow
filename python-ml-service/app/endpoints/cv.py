from fastapi import APIRouter

router = APIRouter()

@router.post("/validate-image")
async def validate_image():
    return {"status": "ok", "message": "dummy CV check"}
