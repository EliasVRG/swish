# Ferramentas (PC)

## Exportar o modelo de detecção

O app procura o modelo em `app/src/main/assets/detector.tflite`. Sem ele, abre normalmente e
mostra "Sem modelo · contagem manual".

```bash
python -m venv .venv
source .venv/bin/activate
pip install ultralytics
python tools/export_model.py
```

- Roda no processador, não precisa de GPU. A primeira vez demora, porque o Ultralytics
  instala sozinho o TensorFlow e os conversores que a exportação usa.
- Python 3.10 a 3.12. Se der problema de instalação no PC, o mesmo script roda no Google Colab:
  é só baixar o `detector.tflite` gerado e colocar na pasta acima.
- `--float` exporta em float32 em vez de int8 (uns 4x maior, para comparar precisão).

Licença: o Ultralytics e os pesos do YOLO11 são AGPL-3.0. Para uso pessoal não muda nada;
para publicar o app na loja, isso precisa ser revisto.
