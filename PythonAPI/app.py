from fastapi import FastAPI, UploadFile, File, HTTPException
from fastapi.responses import JSONResponse
import numpy as np
import cv2

from pipeline import analyze_image

app = FastAPI(title="CV Moderation Service")


@app.get("/health")
def health():
    return {"status": "ok"}


def uploadfile_to_bgr(file: UploadFile) -> np.ndarray:
    contents = file.file.read()
    if not contents:
        raise ValueError("Empty file")

    np_arr = np.frombuffer(contents, np.uint8)
    img_bgr = cv2.imdecode(np_arr, cv2.IMREAD_COLOR)

    if img_bgr is None:
        raise ValueError("Invalid image")

    return img_bgr


@app.post("/analyze-image")
async def analyze_image_endpoint(file: UploadFile = File(...)):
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
