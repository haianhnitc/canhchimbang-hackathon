"""
storage.py (core)
──────────────────
Thin, shared Cloudinary uploader used by every material pipeline (video now,
slide/image later). Uploads a finished local file and returns a normalized
metadata dict for the backend — the backend persists this and never touches the
file bytes itself.
"""

from __future__ import annotations

from pathlib import Path
from typing import Optional

import cloudinary
import cloudinary.uploader

from src import config

_configured = False


def _ensure_configured() -> None:
    global _configured
    if _configured:
        return
    if not (config.CLOUDINARY_CLOUD_NAME and config.CLOUDINARY_API_KEY and config.CLOUDINARY_API_SECRET):
        raise RuntimeError(
            "Cloudinary is not configured: set CLOUDINARY_CLOUD_NAME / "
            "CLOUDINARY_API_KEY / CLOUDINARY_API_SECRET."
        )
    cloudinary.config(
        cloud_name=config.CLOUDINARY_CLOUD_NAME,
        api_key=config.CLOUDINARY_API_KEY,
        api_secret=config.CLOUDINARY_API_SECRET,
        secure=True,
    )
    _configured = True


def upload_asset(
    local_path: Path,
    *,
    public_id: str,
    subfolder: str,
    resource_type: str = "auto",
) -> dict:
    """
    Upload a local file to Cloudinary and return a normalized dict:

        {provider, url, public_id, resource_type, bytes, format,
         duration_seconds, width, height}

    Fields that don't apply to the asset type (e.g. duration for an image) come
    back as None. `subfolder` is appended to CLOUDINARY_BASE_FOLDER, e.g.
    "videos" → "eduone/videos". `resource_type` should be "video" for mp4,
    "image" for png, "raw" for pptx/pdf, or "auto" to let Cloudinary decide.
    """
    _ensure_configured()

    folder = f"{config.CLOUDINARY_BASE_FOLDER}/{subfolder}".strip("/")
    result = cloudinary.uploader.upload_large(
        str(local_path),
        resource_type=resource_type,
        folder=folder,
        public_id=public_id,
        overwrite=True,
        use_filename=False,
        unique_filename=False,
    )

    return {
        "provider": "cloudinary",
        "url": result.get("secure_url"),
        "public_id": result.get("public_id"),
        "resource_type": result.get("resource_type"),
        "bytes": result.get("bytes"),
        "format": result.get("format"),
        "duration_seconds": result.get("duration"),
        "width": result.get("width"),
        "height": result.get("height"),
    }
