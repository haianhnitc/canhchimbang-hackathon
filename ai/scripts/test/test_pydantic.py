from pydantic import BaseModel, Field
from typing import Optional

class GenerateExamRequest(BaseModel):
    num_questions: int = Field(default=4, ge=1)
    figure: Optional[int] = Field(default=None, ge=0)

req = GenerateExamRequest.model_validate({"n": 10, "figure": 2})
print(req)
