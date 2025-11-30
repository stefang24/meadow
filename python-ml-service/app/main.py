from fastapi import FastAPI
from app.endpoints import recommend, cv, moderation

app = FastAPI(title="BS4S Python ML Service")

app.include_router(recommend.router, prefix="/recommend", tags=["recommend"])
app.include_router(cv.router, prefix="/cv", tags=["cv"])
app.include_router(moderation.router, prefix="/moderation", tags=["moderation"])
