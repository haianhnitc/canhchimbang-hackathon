import json
import asyncio
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))

from src.materials.exam.schemas import GenerateExamRequest
from src.materials.exam.service import generate_exam

# NOTE: this script predates the src/ restructure and calls generate_exam()
# with a signature it no longer has (topic=/debug= kwargs, tuple return).
# Left as-is beyond fixing the import paths above — it was already stale.

req = GenerateExamRequest(num_questions=4, figure=2)
print("Request parsed:", req.model_dump())

exam, payloads = generate_exam(
    topic="Math",
    num_questions=4,
    figure=2,
    debug=True
)

for i, p in enumerate(payloads[0].questions):
    print(f"Q{i+1}: figure_content = {p.figure_content}")
