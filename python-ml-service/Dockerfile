# --- STAGE 1: Builder ---
FROM python:3.11-slim AS builder
WORKDIR /build

# Install build dependencies AND OpenCV runtime dependencies
RUN apt-get update && apt-get install -y --no-install-recommends \
    gcc \
    libpq-dev \
    libglib2.0-0 \
    libsm6 \
    libxext6 \
    libxrender-dev \
    libgomp1 \
    libgl1 \
    && rm -rf /var/lib/apt/lists/*

COPY requirements.txt .

# Install CPU-only dependencies
RUN pip install --user --no-cache-dir \
    --index-url https://download.pytorch.org/whl/cpu \
    --extra-index-url https://pypi.org/simple \
    -r requirements.txt

# --- THE STABLE CLEANUP ---
RUN find /root/.local/lib/python3.11/site-packages -name "*.pyc" -delete && \
    find /root/.local/lib/python3.11/site-packages -name "__pycache__" -delete && \
    rm -rf /root/.local/lib/python3.11/site-packages/torch/test \
           /root/.local/lib/python3.11/site-packages/torch/include \
           /root/.local/lib/python3.11/site-packages/scipy/tests \
           /root/.local/lib/python3.11/site-packages/numpy/tests \
           /root/.local/lib/python3.11/site-packages/transformers/tests \
           /root/.local/lib/python3.11/site-packages/sklearn/tests

# --- STAGE 2: Final Image ---
FROM python:3.11-slim
WORKDIR /app

# Install runtime dependencies for OpenCV and PostgreSQL
RUN apt-get update && apt-get install -y --no-install-recommends \
    libpq5 \
    libglib2.0-0 \
    libsm6 \
    libxext6 \
    libxrender1 \
    libgomp1 \
    libgl1 \
    && rm -rf /var/lib/apt/lists/*

ENV SENTENCE_TRANSFORMERS_HOME=/app/model_cache \
    PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PATH=/root/.local/bin:$PATH

# Copy dependencies from builder
COPY --from=builder /root/.local /root/.local

# Copy application code
COPY . .

EXPOSE 8000
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]