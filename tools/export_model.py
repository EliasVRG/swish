"""
Exporta o YOLO11n pré-treinado (COCO) para LiteRT (.tflite) e copia para o app.

Uso (de dentro da pasta do projeto):
    python tools/export_model.py           # int8: menor e mais rápido (padrão)
    python tools/export_model.py --float   # float32: maior, útil para comparar precisão

O arquivo vai para app/src/main/assets/detector.tflite, que é o nome que o app procura
(DetectorConfig.COCO_PRETRAINED). Depois é só compilar e instalar o app de novo.
"""
import shutil
import sys
from pathlib import Path

from ultralytics import YOLO

ROOT = Path(__file__).resolve().parent.parent
TARGET = ROOT / "app" / "src" / "main" / "assets" / "detector.tflite"
IMGSZ = 320  # tamanho de entrada do modelo; o app lê da própria rede, não precisa mudar lá


def main() -> None:
    int8 = "--float" not in sys.argv
    model = YOLO("yolo11n.pt")  # baixa os pesos na primeira vez (~5 MB)
    # int8 calibra a quantização com algumas imagens de exemplo (coco8, baixado sozinho).
    exported = Path(model.export(format="tflite", imgsz=IMGSZ, int8=int8))

    folder = exported if exported.is_dir() else exported.parent
    pattern = "*_int8.tflite" if int8 else "*_float32.tflite"
    source = next(folder.glob(pattern), exported)

    TARGET.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy(source, TARGET)
    size_mb = TARGET.stat().st_size / 1_000_000
    print(f"Copiado {source.name} -> {TARGET.relative_to(ROOT)} ({size_mb:.1f} MB)")


if __name__ == "__main__":
    main()
