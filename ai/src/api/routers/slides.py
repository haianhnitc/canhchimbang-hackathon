from __future__ import annotations

from fastapi import APIRouter
from fastapi.responses import JSONResponse
from starlette.concurrency import run_in_threadpool

from src.materials.slide import GenerateSlideRequest, SlidePlan, SlideResponse
from src.materials.slide.service import plan_slide_deck, render_slide_plan

router = APIRouter(prefix="/slides", tags=["slides"])


@router.post("/plan", response_model=SlidePlan)
async def plan_slides_api(request: GenerateSlideRequest) -> SlidePlan:
    # Step 1 — LLM Planner. Returns the editable SlidePlan (the frontend tweaks
    # placeholder text before sending it back to /generate).
    return await run_in_threadpool(plan_slide_deck, request)


@router.post("/generate", response_model=SlideResponse)
async def generate_slides_api(plan: SlidePlan) -> JSONResponse:
    # Step 2 — render the (edited) plan and upload the .pptx to Cloudinary. Runs
    # off the event loop thread: python-pptx rendering + Cloudinary upload are
    # blocking. Returns URL + metadata for the backend to persist.
    result = await run_in_threadpool(render_slide_plan, plan)
    response = SlideResponse(
        status_code=200,
        message="success",
        job_id=result["job_id"],
        asset=result["asset"],
        metadata=result["metadata"],
    )
    return JSONResponse(status_code=200, content=response.model_dump())
