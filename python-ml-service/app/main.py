from fastapi import FastAPI
from contextlib import asynccontextmanager
from app.endpoints import recommend, cv, moderation, embeddings
from app.database import db

@asynccontextmanager
async def lifespan(app: FastAPI):
    # Startup
    print("🚀 Starting BS4S Python ML Service...")
    await db.connect()
    print("✓ Service ready")
    
    yield
    
    # Shutdown
    print("🛑 Shutting down...")
    await db.disconnect()
    print("✓ Service stopped")

app = FastAPI(
    title="BS4S Python ML Service",
    description="Recommendation system with vector embeddings for student matching",
    version="1.0.0",
    lifespan=lifespan
)

# Register routers
app.include_router(embeddings.router, prefix="/api/embeddings", tags=["embeddings"])
app.include_router(recommend.router, prefix="/api/recommend", tags=["recommend"])
app.include_router(cv.router, prefix="/api/cv", tags=["cv"])
app.include_router(moderation.router, prefix="/api/moderation", tags=["moderation"])

@app.get("/")
async def root():
    return {
        "service": "BS4S Python ML Service",
        "status": "running",
        "version": "1.0.0",
        "endpoints": {
            "embeddings": "/api/embeddings",
            "recommendations": "/api/recommend",
            "cv": "/api/cv",
            "moderation": "/api/moderation",
            "docs": "/docs"
        }
    }

@app.get("/health")
async def health_check():
    return {"status": "healthy"}