from fastapi import APIRouter, UploadFile, File, HTTPException
from fastapi.responses import JSONResponse
import numpy as np
import cv2
from app.services.cv_moderation import analyze_image

router = APIRouter()

def uploadfile_to_bgr(file: UploadFile) -> np.ndarray:
    """Konvertuje UploadFile u OpenCV BGR format"""
    contents = file.file.read()
    if not contents:
        raise ValueError("Empty file")

    np_arr = np.frombuffer(contents, np.uint8)
    img_bgr = cv2.imdecode(np_arr, cv2.IMREAD_COLOR)

    if img_bgr is None:
        raise ValueError("Invalid image")

    return img_bgr


@router.post("/analyze-image")
async def analyze_image_endpoint(file: UploadFile = File(...)):
    """
    Analizira upload-ovanu sliku korisnika.
    
    Validacije:
    - Tačno 1 lice mora biti prisutno
    - NSFW score mora biti ispod threshold-a (0.7)
    
    Returns:
        - status: "ACCEPT" ili "REJECT"
        - reason: "FACE" ili "NSFW" (samo ako je reject)
        - scores: detalji o detekciji
    """
    if file.content_type not in ["image/jpeg", "image/png", "image/webp"]:
        raise HTTPException(status_code=400, detail="Unsupported image format")

    try:
        img_bgr = uploadfile_to_bgr(file)
        result = analyze_image(img_bgr)
        return JSONResponse(content=result)

    except Exception as e:
        return JSONResponse(
            status_code=500,
            content={"error": str(e)}
        )


@router.get("/health")
def health():
    """Health check endpoint za CV modul"""
    return {"status": "ok", "module": "cv_moderation"}