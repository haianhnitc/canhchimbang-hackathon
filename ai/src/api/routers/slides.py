from __future__ import annotations

from io import BytesIO

from fastapi import APIRouter
from fastapi.responses import StreamingResponse

from src.materials.slide import GenerateSlideRequest, SlidePlan
from src.materials.slide.service import plan_slide_deck, render_slide_plan

router = APIRouter(prefix="/slides", tags=["slides"])

_PPTX_MEDIA_TYPE = "application/vnd.openxmlformats-officedocument.presentationml.presentation"


@router.post("/plan", response_model=SlidePlan)
async def plan_slides_api(request: GenerateSlideRequest) -> SlidePlan:
    return plan_slide_deck(request)


@router.post("/generate")
async def generate_slides_api(plan: SlidePlan) -> StreamingResponse:
    deck_bytes, output_path = render_slide_plan(plan)
    return StreamingResponse(
        BytesIO(deck_bytes),
        media_type=_PPTX_MEDIA_TYPE,
        headers={"Content-Disposition": f'attachment; filename="{output_path.name}"'},
    )
