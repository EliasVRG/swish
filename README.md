# Swish

App Android que filma o treino de arremesso de basquete, conta sozinho quantos arremessos e
quantas cestas você fez e guarda as estatísticas de cada treino.

Tudo roda no próprio celular: a detecção da bola, a contagem e o banco de dados. Não há
servidor, conta ou custo mensal.

> **Status:** em desenvolvimento, para uso pessoal. As telas, a câmera, a gravação e o
> histórico funcionam. A contagem automática está implementada, mas ainda não foi validada
> em quadra. Até lá, os parâmetros dela são estimativas, e dá para corrigir a contagem na mão.

## Funcionalidades

- **Treino ao vivo:** câmera no tripé, cronômetro e contadores grandes de arremessos,
  acertos e aproveitamento, com pausa.
- **Contagem automática:** detecta a bola com um modelo YOLO rodando no celular e decide
  se o arremesso foi cesta pela trajetória em relação ao aro.
- **Correção manual:** botões "+ Cesta", "+ Errou" e "Desfazer" durante o treino.
- **Marcação do aro:** na tela de preparo, você arrasta o dedo em volta do aro, e o app
  lembra a marcação para o próximo treino.
- **Vídeo de referência:** opção de gravar o treino em Full HD na galeria
  (`Filmes/Swish`), para conferir a contagem depois.
- **Resumo do treino:** porcentagem, comparação com o treino anterior, maior sequência,
  erros, arremessos por minuto e uma bolinha por arremesso.
- **Histórico:** gráfico de aproveitamento dos últimos treinos, totais e lista de treinos
  salvos.

## Como funciona

```
CameraX ──quadro──▶ FrameAnalyzer ──▶ YoloDetector (LiteRT)
                         │                 └─ recorte em volta do aro → 320×320 → caixas
                         ▼
                   DetectionEngine ──▶ desenho na tela, status e checagem
                         │
                         └─▶ SwishViewModel ──▶ ShotTracker ──▶ ShotCounter ──▶ Room
```

1. A câmera entrega quadros de 1280×720 numa thread própria.
2. O modelo não vê a imagem inteira, só um quadrado em volta do aro. Do meio da quadra a
   bola tem poucos pixels, e o recorte faz ela chegar maior ao modelo.
3. A regra de contagem (`ShotTracker`) segue a bola. Quando a bola passa acima do aro,
   começa um arremesso. Quando ela aparece abaixo do aro, o app vê em que ponto ela cruzou a
   linha do aro: se cruzou entre as laterais, foi cesta. Se a rede esconder a bola, o app
   decide pelo último lugar em que a viu.
4. Ao salvar, o treino vai para um banco SQLite local (Room).

A explicação completa, com os parâmetros e as limitações, está em
[`docs/deteccao-e-contagem.md`](docs/deteccao-e-contagem.md).

## Tecnologias

| Área | Escolha |
|---|---|
| Linguagem e interface | Kotlin, Jetpack Compose, Material 3 |
| Câmera e vídeo | CameraX (prévia, análise de quadros, gravação) |
| Detecção | YOLO11n exportado para LiteRT (TensorFlow Lite), int8 |
| Banco de dados | Room (SQLite), com KSP |
| Estado | ViewModel, StateFlow |
| Testes | JUnit 4 |

O app é nativo de propósito: cada quadro da câmera vai direto para o modelo, sem camadas
intermediárias.

## Requisitos

- Android 10 (API 29) ou mais novo. O app é desenvolvido e testado num Moto G75.
- Android Studio com o Android SDK 35.
- Para gerar o modelo: Python 3.10 a 3.12. Não precisa de GPU.

## Como rodar

1. Clone o repositório e abra a pasta no Android Studio.
2. Gere o modelo de detecção (veja a seção abaixo). Sem ele o app funciona, mas só com
   contagem manual.
3. Conecte o celular com a depuração USB ou Wi-Fi ativada e rode o app. Usar o celular
   de verdade é melhor do que o emulador, porque o app precisa da câmera traseira.

Pela linha de comando:

```bash
./gradlew installDebug   # compila e instala no celular conectado
./gradlew test           # roda os testes de lógica
```

## Modelo de detecção

O app procura o modelo em `app/src/main/assets/detector.tflite`, gerado a partir do
YOLO11n pré-treinado.

```bash
python -m venv .venv
source .venv/bin/activate
pip install ultralytics
python tools/export_model.py           # int8 (padrão)
python tools/export_model.py --float   # float32, para comparar precisão
```

O modelo pré-treinado reconhece apenas a bola (classe "sports ball" do COCO). Por isso o
aro é marcado à mão na tela de preparo. O próximo passo é treinar um modelo próprio que
reconheça bola, aro e tabela. O código já usa o aro detectado quando ele existir.

Mais detalhes em [`tools/README.md`](tools/README.md).

## Estrutura do projeto

```
app/src/main/java/com/elias/swish/
├── data/            Treino (entidade), números agregados, dados de exemplo
│   └── db/          Banco Room: database, DAO e conversores
├── detection/       Detector YOLO (LiteRT), análise de quadros, caixas e região de análise
├── training/        Contador de arremessos e a regra de contagem (ShotTracker)
└── ui/
    ├── camera/      Prévia da câmera, permissão, desenho das detecções
    ├── components/  Peças reutilizáveis: cartões, botões, área da câmera
    ├── format/      Formatação de datas e tempo
    ├── screens/     Início, Histórico, Preparar câmera, Gravando, Resumo
    └── theme/       Cores e tipografia
app/src/test/        Testes da regra de contagem, do contador e das conversões de coordenadas
docs/                Documentação técnica
tools/               Script para exportar o modelo
```

## Testes

Os testes cobrem a lógica que não depende do Android:

- **Regra de contagem:** 9 trajetórias simuladas, entre elas cesta limpa, erro pelo lado,
  bola que bate no aro e cai dentro, bola escondida pela rede, dois arremessos seguidos e
  bola perto da câmera.
- **Contador:** porcentagem, maior sequência e desfazer.
- **Coordenadas:** sobreposição de caixas, região de análise e conversão entre imagem e tela.

## Próximos passos

- [ ] Gravar um treino real com o vídeo de referência e comparar com a contagem anotada à mão.
- [ ] Ajustar os parâmetros da regra de contagem (`TrackerConfig`) com esse vídeo.
- [ ] Treinar um modelo próprio com bola, aro e tabela, para não precisar marcar o aro.
- [ ] Posição de cada arremesso na quadra e aproveitamento por zona.

## Licença

Ainda não há uma licença definida para o código deste repositório.

O modelo de detecção é gerado com o [Ultralytics](https://github.com/ultralytics/ultralytics),
e tanto o Ultralytics quanto os pesos do YOLO11 são distribuídos sob AGPL-3.0. Isso não
afeta o uso pessoal, mas precisa ser revisto antes de publicar o app numa loja ou de
distribuir o modelo junto com ele.
