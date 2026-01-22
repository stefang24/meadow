"""
CV Moderation Service
Koristi OpenCV za detekciju lica i Falconsai model za NSFW detekciju
"""
import cv2
import numpy as np
from PIL import Image
from transformers import pipeline

# OpenCV Face Detection (Haar Cascade)
face_cascade = cv2.CascadeClassifier(
    cv2.data.haarcascades + 'haarcascade_frontalface_default.xml'
)

# Thresholds
NSFW_THRESHOLD = 0.7
FACE_CONF_THRESHOLD = 0.3  # Niži threshold jer koristimo area kao confidence


def detect_faces(img_bgr):
    """
    Detektuje lica koristeći OpenCV Haar Cascade.
    
    Args:
        img_bgr: Slika u BGR formatu (OpenCV format)
    
    Returns:
        dict sa 'faces' (broj lica) i 'best_confidence' (procena kvaliteta)
    """
    gray = cv2.cvtColor(img_bgr, cv2.COLOR_BGR2GRAY)
    faces = face_cascade.detectMultiScale(
        gray,
        scaleFactor=1.1,
        minNeighbors=5,
        minSize=(30, 30)
    )
    
    if len(faces) == 0:
        return {
            "faces": 0,
            "best_confidence": 0.0
        }
    
    # Za Haar Cascade nemamo confidence score, ali možemo koristiti veličinu lica
    # Veće lice = verovatno bolja detekcija
    if len(faces) > 0:
        # Uzmi najveće lice kao "best"
        areas = [(w * h) for (x, y, w, h) in faces]
        max_area = max(areas)
        # Normalizuj na 0-1 skalu (pretpostavljamo da lice od 100x100+ piksela je "high confidence")
        confidence = min(1.0, max_area / (100 * 100))
    else:
        confidence = 0.0
    
    return {
        "faces": len(faces),
        "best_confidence": float(confidence)
    }


# NSFW Classification Model
print("Učitavanje NSFW modela...")
classifier = pipeline(
    "image-classification",
    model="Falconsai/nsfw_image_detection"
)
print("NSFW model učitan!")


def nsfw_check(img_pil):
    """
    Proverava NSFW sadržaj korištenjem Falconsai modela.
    
    Args:
        img_pil: Slika u PIL formatu
    
    Returns:
        float: NSFW score (0-1)
    """
    results = classifier(img_pil)
    nsfw_score = next(
        x["score"] for x in results if x["label"] == "nsfw"
    )
    return float(nsfw_score)


def bgr_to_pil(img_bgr):
    """Konvertuje BGR (OpenCV) u PIL format"""
    img_rgb = cv2.cvtColor(img_bgr, cv2.COLOR_BGR2RGB)
    return Image.fromarray(img_rgb)


def analyze_image(img_bgr):
    """
    Analizira sliku i vraća rezultat provere.
    Koristi OpenCV (face detection) i Falconsai (NSFW detection).
    
    Args:
        img_bgr: Slika u BGR formatu (OpenCV)
    
    Returns:
        dict sa 'status', 'reason', i 'scores'
        
    Status može biti:
        - "ACCEPT": Slika je validna
        - "REJECT": Slika je odbijena
    
    Reason (samo za REJECT):
        - "FACE": Problem sa licima (nije tačno 1 lice ili low confidence)
        - "NSFW": NSFW sadržaj detektovan
    """
    print("Analiza slike započeta...")
    
    # 1. Provera lica
    print("1. Provera lica...")
    face_info = detect_faces(img_bgr)
    print(f"   Detektovano lica: {face_info['faces']}, confidence: {face_info['best_confidence']}")

    if face_info["faces"] != 1 or face_info["best_confidence"] < FACE_CONF_THRESHOLD:
        return {
            "status": "REJECT",
            "reason": "FACE",
            "scores": {
                "faces": face_info["faces"],
                "face_confidence": face_info["best_confidence"]
            }
        }
    
    # 2. NSFW provera
    print("2. NSFW provera...")
    img_pil = bgr_to_pil(img_bgr)
    nsfw_score = nsfw_check(img_pil)
    print(f"   NSFW score: {nsfw_score}")

    if nsfw_score >= NSFW_THRESHOLD:
        return {
            "status": "REJECT",
            "reason": "NSFW",
            "scores": {
                "nsfw": nsfw_score
            }
        }
    
    # 3. Sve je OK
    print("3. Slika prošla sve provere!")
    return {
        "status": "ACCEPT",
        "reason": None,
        "scores": {
            "faces": face_info["faces"],
            "face_confidence": face_info["best_confidence"],
            "nsfw": nsfw_score
        }
    }