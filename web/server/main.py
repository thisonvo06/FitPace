from pathlib import Path

from fastapi import FastAPI
from fastapi.staticfiles import StaticFiles

from . import db
from .api import router

STATIC_DIR = Path(__file__).resolve().parent.parent / "static"

app = FastAPI(title="FitPace Web", version="0.2.3")


@app.middleware("http")
async def no_cache(request, call_next):
    """开发期禁用静态资源缓存，避免改完前端后浏览器仍用旧页面。"""
    response = await call_next(request)
    response.headers["Cache-Control"] = "no-cache, no-store, must-revalidate"
    response.headers["Pragma"] = "no-cache"
    response.headers["Expires"] = "0"
    return response


db.init_db()
app.include_router(router)
app.mount("/", StaticFiles(directory=STATIC_DIR, html=True), name="static")
