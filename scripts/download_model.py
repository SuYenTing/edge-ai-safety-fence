from pathlib import Path
import urllib.request

MODEL_URL = "https://your-server.example.com/models/efficientdet_lite0.tflite"
OUTPUT_DIR = Path("app/src/main/assets/models")
OUTPUT_FILE = OUTPUT_DIR / "efficientdet_lite0.tflite"


def main():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

    if OUTPUT_FILE.exists() and OUTPUT_FILE.stat().st_size > 0:
        print(f"Model already exists: {OUTPUT_FILE}")
        return

    print(f"Downloading model from: {MODEL_URL}")
    urllib.request.urlretrieve(MODEL_URL, OUTPUT_FILE)

    if not OUTPUT_FILE.exists() or OUTPUT_FILE.stat().st_size == 0:
        raise RuntimeError("Model download failed or file is empty")

    print(f"Model saved to: {OUTPUT_FILE}")
    print(f"Model size: {OUTPUT_FILE.stat().st_size} bytes")


if __name__ == "__main__":
    main()
