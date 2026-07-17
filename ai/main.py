"""
main.py
───────
Thin CLI shim so `python main.py ...` keeps working from the repo root.
See src/cli/main.py for the actual argument parsing and dispatch.
"""

from src.cli.main import main

if __name__ == "__main__":
    main()
