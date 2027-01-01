FROM python:3.12-slim

WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY app.py storage.py ./
COPY static ./static

ENV HOST=0.0.0.0
ENV PORT=8088
ENV DB_PATH=/app/data/garminpulse_sync.db

EXPOSE 8088
CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "8088"]
