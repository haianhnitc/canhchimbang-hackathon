#!/usr/bin/env python3
"""
test_deepseek.py
────────────────
Reads a markdown file and sends its content as a prompt to the DeepSeek API.
Prints the JSON response beautifully, along with input and output token counts.
"""

import argparse
import json
import os
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))

from openai import OpenAI
from src import config

def main():
    parser = argparse.ArgumentParser(description="Test DeepSeek LLM with a markdown prompt.")
    parser.add_argument("md_file", type=str, help="Relative path to a .md file to use as the user prompt")
    args = parser.parse_args()

    filepath = os.path.abspath(args.md_file)
    if not os.path.isfile(filepath):
        print(f"Error: File '{filepath}' not found.")
        sys.exit(1)

    with open(filepath, "r", encoding="utf-8") as f:
        user_prompt = f.read()

    print(f"[*] Reading prompt from: {args.md_file} ({len(user_prompt)} characters)")

    if not config.DEEPSEEK_API_KEY:
        print("Error: DEEPSEEK_API_KEY is not set. Please set it in your .env file or environment variables.")
        sys.exit(1)

    client = OpenAI(
        api_key=config.DEEPSEEK_API_KEY,
        base_url=config.DEEPSEEK_BASE_URL,
    )

    # system_prompt = "You are a helpful assistant. Respond ONLY with valid JSON. No preamble, no markdown fences."

    print("[*] Invoking DeepSeek LLM...\n")
    
    try:
        response = client.chat.completions.create(
            model=config.DEEPSEEK_MODEL,
            temperature=config.DEFAULT_TEMPERATURE,
            max_tokens=config.MAX_TOKENS,
            messages=[
                {"role": "user", "content": user_prompt},
            ],
            response_format={
                "type": "json_object",
            }
        )
    except Exception as e:
        print(f"API Error: {e}")
        sys.exit(1)

    raw_content = response.choices[0].message.content.strip()
    usage = response.usage
    
    # Strip ```json ... ``` fences if present to ensure pure JSON
    cleaned = re.sub(r"^```(?:json)?\s*", "", raw_content.strip(), flags=re.IGNORECASE)
    cleaned = re.sub(r"\s*```$", "", cleaned)
        
    print("=" * 60)
    print("🤖 LLM Response (JSON)")
    print("=" * 60)
    
    try:
        parsed_data = json.loads(cleaned)
        # Beautifully print the JSON using rich if available, else fallback to standard json.dumps
        try:
            from rich.console import Console
            from rich.syntax import Syntax
            
            formatted_json = json.dumps(parsed_data, indent=2, ensure_ascii=False)
            console = Console()
            syntax = Syntax(formatted_json, "json", theme="monokai", line_numbers=False)
            console.print(syntax)
        except ImportError:
            formatted_json = json.dumps(parsed_data, indent=2, ensure_ascii=False)
            # Add simple ANSI colors for terminal if rich is not installed
            print(f"\033[92m{formatted_json}\033[0m")
    except json.JSONDecodeError:
        print("Warning: The response was not valid JSON. Printing raw output:")
        print(raw_content)

    print("\n" + "=" * 60)
    print("📊 Token Usage")
    print("=" * 60)
    if usage:
        print(f"Input Tokens (Prompt)     : {usage.prompt_tokens}")
        print(f"Output Tokens (Completion): {usage.completion_tokens}")
        print(f"Total Tokens              : {usage.total_tokens}")
    else:
        print("Token usage data not available in the response.")
    print("=" * 60 + "\n")

if __name__ == "__main__":
    main()
