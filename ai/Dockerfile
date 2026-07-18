# Use an official lightweight Python image
FROM python:3.11-slim

# Set environment variables
ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

# Set the working directory in the container
WORKDIR /app

# System dependencies required by the video pipeline:
#   - build-essential/pkg-config/libcairo2-dev/libpango1.0-dev/libglib2.0-dev/libffi-dev:
#     needed to build ManimPango (Manim's non-LaTeX text renderer).
#   - ffmpeg: our own media_utils.py shells out to ffmpeg/ffprobe directly for
#     padding/muxing/concatenating clips (Manim's bundled pyav is not enough for that).
#   - texlive*/tipa/dvisvgm: minimal LaTeX toolchain so Manim's MathTex (math formulas)
#     works. This is the single biggest contributor to image size here; drop it if
#     lecture videos never need rendered math notation.
RUN apt-get update && apt-get install -y --no-install-recommends \
        build-essential \
        pkg-config \
        libcairo2-dev \
        libpango1.0-dev \
        libglib2.0-dev \
        libffi-dev \
        ffmpeg \
        texlive \
        texlive-latex-extra \
        texlive-fonts-extra \
        texlive-science \
        tipa \
        dvisvgm \
    && rm -rf /var/lib/apt/lists/*

# Copy only the requirements file first to leverage Docker's build cache
COPY requirements.txt .

# Install Python dependencies
RUN pip install --no-cache-dir -r requirements.txt

# Copy the rest of the application code
COPY . .

# Expose the port that FastAPI will run on
EXPOSE 1234

# Set the default command to run the FastAPI app
CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "1234"]
