# Detecção, contagem automática e vídeo de referência

Este documento descreve o que mudou depois da parte 6 (Room). Tudo o que dava para fazer
sem o vídeo de treino foi feito: o app analisa a câmera, roda um modelo de detecção quando
ele está presente, conta arremessos e acertos sozinho e grava o vídeo de referência.

Nada foi commitado.

## Como testar

1. **Exportar o modelo** (uma vez, no PC): veja `tools/README.md`. O resultado é
   `app/src/main/assets/detector.tflite`. Sem esse arquivo o app funciona, mas só com contagem manual.
2. **Apagar** `app/src/main/java/com/elias/swish/ui/screens/PlaceholderScreen.kt` (sobrou da parte 2).
3. **Compilar e instalar** no G75.
4. **Na quadra**: tripé no meio da quadra, celular em pé. Em *Preparar câmera*, arraste o dedo
   formando um retângulo em volta do aro (só o aro, não a tabela). O contorno branco fraco que
   aparece é a região que vai para o modelo; a bola, quando detectada, ganha um círculo laranja.
5. Ligue *Gravar vídeo do treino* se quiser o vídeo de referência e toque em *Começar a gravar*.
6. Anote à mão as tentativas e os acertos e compare com o Resumo. O vídeo fica em Filmes/Swish.

Os testes automáticos rodam com `./gradlew test` (ou clicando no ícone ao lado da classe de teste
no Android Studio). Os 17 testes de `app/src/test` passaram aqui.

## Como funciona

```
CameraX ──quadro──▶ FrameAnalyzer ──▶ YoloDetector (LiteRT)
                         │                 └─ recorte em volta do aro → 320×320 → caixas
                         ▼
                   DetectionEngine ──▶ frames (StateFlow) ──▶ DetectionOverlay, chips, checagem
                         │
                         └─ onFrame ──▶ SwishViewModel ──▶ ShotTracker ──▶ ShotCounter
```

- A câmera entrega quadros de 1280×720 numa thread própria. Se a análise atrasar, quadros
  velhos são descartados (nunca acumula fila).
- O modelo não vê a imagem inteira: vê um quadrado em volta do aro (`analysisRegion`), cerca de
  5 larguras de aro de lado. Do meio da quadra a bola tem poucos pixels; recortando, ela chega
  ao modelo bem maior.
- O modelo pronto do COCO só sabe "bola esportiva" (classe 32). Por isso o aro é marcado à mão.
  Com o modelo próprio (bola, aro, tabela), o aro detectado passa a ser usado quando não houver
  aro marcado; o código já trata isso.

### A regra de contagem (`training/ShotTracker.kt`)

Coordenadas normalizadas da imagem (0 a 1, y para baixo). A cada quadro:

1. **Esperando**: a bola entra na zona acima do aro (até 3 larguras de aro para cada lado e
   6 para cima) → começa um arremesso.
2. **Acima do aro**: guarda a última posição acima da linha do aro (o centro dele).
   - A bola aparece **abaixo do aro**: liga a última posição de cima com a de baixo e vê em
     que x ela cruzou a linha. Entre as laterais do aro (com 10% de folga) → **cesta**;
     fora → **erro**.
   - A bola **some** por 1,2 s (a rede costuma escondê-la): se a última vez foi logo acima do
     aro, por dentro dele e descendo → **cesta**; senão → **erro**.
3. **Pausa** de 1 s depois de contar, para o rebote não virar outro arremesso.

Bola mais larga que 0,9 aro é ignorada: está perto da câmera (na mão de quem arremessa),
não na cesta. Uma bola de verdade na altura da cesta mede uns 0,53 aro.

Todos esses números ficam em `training/TrackerConfig.kt`, com comentário. São o ponto de
partida e vão ser ajustados com o vídeo de referência.

## Arquivos

### Novos

| Arquivo | O que faz |
|---|---|
| `detection/Box.kt` | Retângulo normalizado (0..1) e cálculo de sobreposição (IoU). |
| `detection/Detection.kt` | Classes reconhecidas, uma detecção, o resultado de um quadro e a supressão de caixas repetidas (NMS). |
| `detection/AnalysisRegion.kt` | Calcula o quadrado em volta do aro que vai para o modelo. |
| `detection/DetectorConfig.kt` | Qual arquivo de modelo usar e o que cada classe significa. `COCO_PRETRAINED` é o atual. |
| `detection/ObjectDetector.kt` | Interface de um detector. |
| `detection/YoloDetector.kt` | Roda o YOLO no LiteRT: gira, recorta, faz letterbox, roda e converte as caixas de volta. Aceita modelo float ou int8. |
| `detection/FrameAnalyzer.kt` | Recebe os quadros do CameraX e chama o detector. |
| `detection/DetectionEngine.kt` | Carrega o modelo em segundo plano, mede os fps e publica o último quadro. |
| `training/ShotTracker.kt` | A regra de contagem descrita acima. |
| `training/TrackerConfig.kt` | Os parâmetros da regra. |
| `ui/camera/FillCenterMapping.kt` | Converte entre coordenadas da imagem e pixels da tela, imitando o corte do PreviewView. |
| `ui/camera/DetectionOverlay.kt` | Desenha região, aro e bola por cima da câmera; com o dedo, marca o aro. |
| `ui/components/DetectionStatusChip.kt` | Etiqueta "Detecção · 21 fps" / "Sem modelo · contagem manual". |
| `app/src/test/...` | 17 testes: regra de contagem (9 trajetórias simuladas), contador, caixas, região e mapeamento de tela. |
| `tools/export_model.py`, `tools/README.md` | Exporta o YOLO11n para `.tflite` e copia para o app. |

### Alterados

| Arquivo | O que mudou |
|---|---|
| `ui/camera/CameraPreview.kt` | Liga também a análise de quadros e a gravação de vídeo. Prévia e análise em 16:9. Se o celular não aceitar as três coisas juntas, tenta sem a análise e depois só a prévia. Avisa quando a câmera ficou pronta. |
| `ui/components/CameraArea.kt` | Repassa análise, vídeo e o aviso de câmera pronta. |
| `ui/SwishViewModel.kt` | Cria o `DetectionEngine`; liga a contagem automática durante a gravação; guarda o aro marcado e a opção de vídeo (SharedPreferences); grava, pausa e para o vídeo. |
| `ui/SwishApp.kt` | Passa detecção, aro e vídeo para as telas. |
| `ui/screens/SetupScreen.kt` | Câmera com desenho das detecções e marcação do aro; checagem real (modelo, aro, bola); chave "Gravar vídeo do treino". Os itens fixos da parte 4 saíram. |
| `ui/screens/RecordingScreen.kt` | Desenho das detecções; etiqueta de status; os botões de simulação viraram **Correção manual**, com **Desfazer**. |
| `ui/screens/SummaryScreen.kt` | Cartão "Vídeo salvo" quando o vídeo foi gravado. |
| `training/ShotCounter.kt` | Ganhou `undo()`. |
| `app/build.gradle.kts` | `minSdk` 26 → **29**; `noCompress "tflite"`; dependências LiteRT, `camera-video` e JUnit. |
| `gradle/libs.versions.toml` | LiteRT 1.0.1, `camera-video` 1.4.2, JUnit 4.13.2. |
| `.gitignore` | Ignora `.venv/`, `*.pt` e as pastas de exportação do YOLO. |

## Vídeo de referência

- Liga em *Preparar câmera* e a escolha fica lembrada.
- Grava em Full HD, sem áudio (não precisa de permissão de microfone), em `Filmes/Swish/swish_AAAAMMDD_HHMMSS.mp4`.
- A pausa do treino pausa o vídeo. Descartar o treino **não** apaga o vídeo.
- `minSdk` subiu para 29 (Android 10) porque é a partir dele que dá para salvar na galeria
  sem pedir permissão de armazenamento. O G75 está bem acima disso.

## Limitações conhecidas

- **Sem o vídeo ainda não dá para saber a precisão.** Os parâmetros são palpites razoáveis.
- O modelo do COCO foi treinado com bolas de vários esportes, de perto. De longe e pequena, a
  bola vai escapar em parte dos quadros; o modelo próprio deve resolver isso.
- Celular em pé (retrato). Pode ser que deitado enquadre melhor; vale testar quando for à quadra.
- O vídeo grava a 30 fps (o padrão). 60 fps depende do aparelho e fica para depois.
- `ImageProxy.toBitmap()` cria um bitmap novo a cada quadro. Funciona, mas é o primeiro ponto
  a otimizar se a análise ficar lenta.
- Não compilei o app aqui (sem Android SDK no meu ambiente). Os testes de lógica rodaram num
  projeto Kotlin à parte, com os mesmos arquivos.

## Próximos passos

1. Ir à quadra com o modelo pronto, gravar o vídeo de referência e anotar a contagem real.
2. Medir a contagem do app contra a anotada e ajustar `TrackerConfig`.
3. Treinar o modelo próprio (bola, aro, tabela) no Colab, com bases públicas e quadros do seu vídeo.
