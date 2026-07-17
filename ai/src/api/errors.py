"""
errors.py
─────────
Shared exception handlers registered on the FastAPI app, used by every
material router (exams, videos, lectures, ...).
"""

from __future__ import annotations

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import BaseModel, Field
from typing import Optional


class ErrorResponse(BaseModel):
    status_code: int
    message: str
    data: Optional[list] = Field(default=None)


def _error_response(status_code: int, message: str) -> JSONResponse:
    payload = ErrorResponse(status_code=status_code, message=message, data=None)
    return JSONResponse(status_code=status_code, content=payload.model_dump())


def register_error_handlers(app: FastAPI) -> None:
    @app.exception_handler(RequestValidationError)
    async def request_validation_exception_handler(_: Request, exc: RequestValidationError) -> JSONResponse:
        message = "; ".join(error["msg"] for error in exc.errors())
        return _error_response(422, message)

    @app.exception_handler(NotImplementedError)
    async def not_implemented_exception_handler(_: Request, exc: NotImplementedError) -> JSONResponse:
        return _error_response(501, str(exc))

    @app.exception_handler(ValueError)
    async def value_error_exception_handler(_: Request, exc: ValueError) -> JSONResponse:
        return _error_response(400, str(exc))

    @app.exception_handler(Exception)
    async def unhandled_exception_handler(_: Request, exc: Exception) -> JSONResponse:
        return _error_response(500, str(exc))
