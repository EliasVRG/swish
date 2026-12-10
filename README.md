# Swish

App Android para treinar. Tem duas abas:

- **Arremesso:** filma o treino de arremesso de basquete, conta sozinho quantos arremessos e
  quantas cestas você fez e guarda as estatísticas de cada treino.
- **Musculação:** roda treinos de academia montados no GPT e importados como JSON, com
  séries, descanso automático e exercícios por tempo.

Tudo roda no próprio celular: a detecção da bola, a contagem e o banco de dados. Não há
servidor, conta ou custo mensal. A internet só é usada para buscar o "Como fazer" dos
exercícios na [wger](https://wger.de).

> **Status:** em desenvolvimento, para uso pessoal. As telas, a câmera, a gravação e o
> histórico funcionam. A contagem automática está implementada, mas ainda não foi validada
> em quadra. Até lá, os parâmetros dela são estimativas, e dá para corrigir a contagem na mão.

## Funcionalidades

### Arremesso

- **Treino ao vivo:** câmera no tripé, cronômetro e contadores grandes de arremessos,
  acertos e aproveitamento, com pausa.
- **Contagem automática:** detecta a bola com um modelo YOLO rodando no celular e decide
  se o arremesso foi cesta pela trajetória em relação ao aro.
- **Correção manual:** botões "+ Cesta", "+ Errou" e "Desfazer" durante o treino.
- **Marcar sem tocar na tela** (mão suja de quadra): Controle/Volume +: 1 clique cesta ·
  2 errou · 3 desfaz. Funciona com o Volume + do celular e com o botão de um controle
  Bluetooth de selfie (de longe, com o celular no tripé). Nos botões do próprio celular,
  segurar também desfaz, e o Volume − marca errou na hora. Fone Bluetooth: 1 toque = cesta
  (2 e 3 toques dependem do fone e muitos não mandam). Cada comando toca um bipe diferente.
- **Marcação do aro:** na tela de preparo, você arrasta o dedo em volta do aro, e o app
  lembra a marcação para o próximo treino.
- **Vídeo de referência:** opção de gravar o treino em Full HD na galeria
  (`Filmes/Swish`), para conferir a contagem depois.
- **Resumo do treino:** porcentagem, comparação com o treino anterior, maior sequência,
  erros, arremessos por minuto e uma bolinha por arremesso.
- **Histórico:** gráfico de aproveitamento dos últimos treinos, totais e lista de treinos
  salvos.

### Musculação

- **Treinos importados:** você gera o treino no GPT e cola o JSON no app (veja
  [Como colocar um treino de musculação](#como-colocar-um-treino-de-musculação)).
- **Séries com reps e peso:** botões − e + (1 rep, 2,5 kg) ou toque no número para digitar.
  Séries diferentes no mesmo exercício são permitidas (pirâmide).
- **Descanso automático:** marcar a série começa o descanso em tela cheia, com −15 s, +15 s e
  Pular descanso. Bipe no fim.
- **Exercícios por tempo:** prancha e outras isometrias começam com 3 s de "Prepare-se" e
  depois contam o "Segura!". Dá para parar antes e marcar o tempo que você segurou.
- **Avanço manual:** o app nunca troca de exercício sozinho. Anterior, Pular/Próximo e um chip
  por exercício para ir direto a qualquer um.
- **Como fazer:** imagem, músculos, equipamento e passo a passo vindos da wger. Fica guardado
  no celular depois da primeira vez.
- **Resumo e exportação:** minutos, séries, volume (reps × peso) e o que foi feito em cada
  exercício. Exporta o JSON com o que você fez, pelo compartilhar do Android ou num arquivo.
- **Editar e apagar:** o ⋮ de cada treino abre Editar e Apagar; em Feitos, Apagar.
- **Feitos:** lista dos treinos terminados; tocar abre o resumo.
- **Gráficos de evolução** (no topo de Feitos): total de treinos e de volume, o volume dos
  últimos 7 treinos e a evolução de um exercício escolhido nos chips. Com peso, o gráfico mostra
  a maior carga de cada treino; peso do corpo mostra as reps da melhor série; isometria, os
  segundos. Exercícios com o mesmo nome em treinos diferentes somam no mesmo gráfico.
- **Relatório:** o botão Relatório, no topo da aba, exporta um CSV com os treinos cadastrados e
  todos os treinos feitos, uma linha por série (plano e feito lado a lado, com o volume). Abre
  no Excel e no Google Planilhas; a coluna Tipo separa Cadastrado de Feito. Compartilhar manda o
  arquivo (WhatsApp, Drive, e-mail); Salvar arquivo grava onde você escolher.
- **Ordem e dias:** cada treino tem a letra da divisão (A, B, C) e os dias fixos da semana,
  no JSON ou na edição. A lista segue a ordem.

### Agenda

- **Semana:** segunda a domingo, com o que está marcado em cada dia (treinos de musculação e
  Arremesso) e o que já foi feito. Hoje, tocar num item que falta começa esse treino.
- **Ofensiva:** quantos dias planejados seguidos você cumpriu, e o recorde. Conta só os dias
  com treino marcado: se você marcou 3 dias na semana, só esses 3 contam. Um dia vale quando
  tudo dele foi feito; na musculação vale qualquer treino (era o A e você fez o B, conta).
  Hoje só quebra quando o dia acabar. Treino em dia de descanso aparece, mas não soma.
- Os dias do Arremesso ficam no cartão **Dias de arremesso**, na tela inicial.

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

## Como colocar um treino de musculação

O app não tem editor de treino. Quem monta o treino é o GPT (ou outra IA), e o app importa o
resultado. O caminho é este:

1. No app, abra a aba **Musculação**, toque em **Importar JSON** e depois em **Copiar pedido
   para o GPT**. Ou copie o pedido abaixo.
2. No GPT, cole o pedido e escreva embaixo o que você quer. Por exemplo: "Treino A de peito,
   ombro e tríceps, 4 exercícios, nível intermediário, cargas para quem faz supino com 40 kg".
3. Copie a resposta inteira do GPT. Se ele escrever algo antes ou depois do JSON, ou puser o
   JSON entre crases, tudo bem: o app pega só o trecho do primeiro `{` ao último `}`.
4. Volte ao app, toque em **Colar** e depois em **Importar**. Se tiver algum erro, o app diz
   onde, por exemplo `Exercício 2 ("Supino"), série 3: falta "reps".` Peça ao GPT para
   corrigir, ou corrija no próprio campo.
5. Para vários treinos (A, B, C), repita: um JSON por treino.

Para mudar um treino depois de importado, toque no ⋮ do cartão e escolha **Editar**: dá
para trocar nome, descanso, ordem, dias da semana e tipo dos exercícios, peso do corpo, séries,
reps, peso e tempo. No mesmo menu, **Apagar** tira o treino da lista. Em Feitos, o ⋮ apaga um
treino feito.

Os dias do Arremesso não vêm de JSON: escolha no cartão **Dias de arremesso**, na tela inicial
da aba Arremesso.

### O pedido para o GPT

O mesmo texto está em `app/src/main/java/com/elias/swish/lifting/GptPrompt.kt`. Se mudar um,
mude o outro.

```text
Monte meu treino e responda SÓ com um JSON neste formato, sem texto antes ou depois:

{
  "formato": "swish-treino/1",
  "nome": "Treino A – ...",
  "ordem": "A",
  "dias": ["seg", "qui"],
  "descanso_padrao_s": 90,
  "exercicios": [
    {
      "nome": "nome do exercício em português",
      "busca": "nome do exercício em inglês",
      "tipo": "reps",
      "descanso_s": 90,
      "series": [ { "reps": 10, "peso_kg": 40 } ],
      "obs": "dica curta (opcional)"
    }
  ]
}

Regras:
- "tipo" é "reps" (repetições e peso) ou "tempo" (isometria, como prancha).
- Para "tempo", cada série é { "tempo_s": 45 }.
- Uma entrada em "series" para cada série. Séries com reps ou peso diferentes são permitidas.
- "peso_kg": null quando for peso do corpo.
- "busca" é o nome mais comum do exercício em inglês (ex.: "bench press").
- "ordem" é a letra do treino na divisão (A, B, C...). O app faz os treinos nessa ordem.
- "dias" são os dias da semana desse treino: "seg", "ter", "qua", "qui", "sex", "sab", "dom". Distribua os treinos da divisão pelos dias que eu disser que posso treinar.
- Um treino por JSON. Se forem vários treinos (A, B, C), mande um JSON separado para cada.
```

### O formato `swish-treino/1`

| Campo | Obrigatório | O que é |
|---|---|---|
| `nome` | sim | Nome do treino, como aparece na lista. |
| `ordem` | não | Letra do treino na divisão (`"A"`, `"B"`...), até 3 caracteres. A lista segue essa ordem. |
| `dias` | não | Dias da semana do treino, como `["seg", "qui"]` (`seg`, `ter`, `qua`, `qui`, `sex`, `sab`, `dom`; aceita também "segunda", "sábado"). É o que monta a agenda. |
| `descanso_padrao_s` | não | Descanso entre séries, em segundos. Sem ele, 90. |
| `exercicios` | sim | Lista com pelo menos um exercício. |
| `exercicios[].nome` | sim | Nome do exercício, em português. |
| `exercicios[].busca` | não | Nome em inglês, usado para achar o "Como fazer" na wger. |
| `exercicios[].tipo` | não | `"reps"` ou `"tempo"`. Sem ele, o app deduz pela primeira série. |
| `exercicios[].descanso_s` | não | Descanso só deste exercício. Ganha do padrão. |
| `exercicios[].series` | sim | Uma entrada por série: `{ "reps": 10, "peso_kg": 40 }` ou `{ "tempo_s": 45 }`. |
| `exercicios[].obs` | não | Dica curta, aparece embaixo do nome do exercício. |

Detalhes:

- `"peso_kg": null` (ou sem `peso_kg`) é peso do corpo. Essas séries não entram no volume.
- Números como texto também valem: `"12"` e `"12,5"`.
- Exemplo de exercício por tempo:
  `{ "nome": "Prancha", "busca": "plank", "tipo": "tempo", "series": [ { "tempo_s": 45 }, { "tempo_s": 45 } ] }`

### O que sai na exportação

No resumo, **Compartilhar** e **Salvar arquivo** exportam o mesmo formato, com três campos a
mais:

- `executado_em`: data e hora de início, como `"2026-10-29T18:30"`;
- `duracao_min`: duração em minutos;
- `feito` em cada série: o que você fez de verdade (`{ "reps": 8, "peso_kg": 42.5 }` ou
  `{ "tempo_s": 38 }`), ou `null` se a série foi pulada.

Dá para mandar esse arquivo de volta para o GPT e pedir o próximo treino com base no que você
fez. Também dá para importá-lo de novo no app: ele volta como plano, sem os campos acima.

## Tecnologias

| Área | Escolha |
|---|---|
| Linguagem e interface | Kotlin, Jetpack Compose, Material 3 |
| Câmera e vídeo | CameraX (prévia, análise de quadros, gravação) |
| Detecção | YOLO11n exportado para LiteRT (TensorFlow Lite), int8 |
| Banco de dados | Room (SQLite), com KSP |
| JSON dos treinos | kotlinx.serialization (só a leitura em árvore, sem o plugin) |
| Como fazer | API pública da [wger](https://wger.de/api/v2/), sem chave |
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
├── data/            Treinos salvos (entidades), números agregados, cache da wger
│   └── db/          Banco Room: database, DAOs, migração e conversores
├── detection/       Detector YOLO (LiteRT), análise de quadros, caixas e região de análise
├── lifting/         Musculação: modelo do treino, JSON, treino em andamento, cronômetros, wger
├── schedule/        Agenda: dias da semana, semana planejada e ofensiva
├── training/        Contador de arremessos e a regra de contagem (ShotTracker)
└── ui/
    ├── agenda/      Aba Agenda: semana e ofensiva
    ├── camera/      Prévia da câmera, permissão, desenho das detecções
    ├── components/  Peças reutilizáveis: cartões, botões, área da câmera, dias da semana
    ├── format/      Formatação de datas, tempo e números
    ├── lifting/     Telas da Musculação: lista, importar, treino, descanso, resumo, como fazer
    ├── screens/     Arremesso: Início, Histórico, Preparar câmera, Gravando, Resumo
    └── theme/       Cores e tipografia
app/src/test/        Testes da lógica (contagem, JSON dos treinos, séries, cronômetros, wger)
docs/                Documentação técnica
tools/               Script para exportar o modelo
```

## Testes

Os testes cobrem a lógica que não depende do Android:

- **Regra de contagem:** 9 trajetórias simuladas, entre elas cesta limpa, erro pelo lado,
  bola que bate no aro e cai dentro, bola escondida pela rede, dois arremessos seguidos e
  bola perto da câmera.
- **Contador:** porcentagem, maior sequência e desfazer.
- **Botões físicos:** 1, 2 e 3 cliques do volume/controle de selfie, "segurar" no celular, botões de fone.
- **Coordenadas:** sobreposição de caixas, região de análise e conversão entre imagem e tela.
- **JSON dos treinos:** leitura do formato, mensagens de erro, ida e volta da exportação e volume.
- **Treino em andamento:** ajustes das séries, marcar e desmarcar, descanso ±15 s, isometria.
- **wger:** escolha do exercício certo na busca, português antes de inglês, limpeza do HTML.
- **Agenda:** dias planejados, qual treino feito marca qual planejado, ofensiva e recorde.

## Próximos passos

- [ ] Gravar um treino real com o vídeo de referência e comparar com a contagem anotada à mão.
- [ ] Ajustar os parâmetros da regra de contagem (`TrackerConfig`) com esse vídeo.
- [ ] Treinar um modelo próprio com bola, aro e tabela, para não precisar marcar o aro.
- [ ] Posição de cada arremesso na quadra e aproveitamento por zona.
- [x] Musculação: gráfico de carga por exercício ao longo das semanas.

## Licença

Ainda não há uma licença definida para o código deste repositório.

O modelo de detecção é gerado com o [Ultralytics](https://github.com/ultralytics/ultralytics),
e tanto o Ultralytics quanto os pesos do YOLO11 são distribuídos sob AGPL-3.0. Isso não
afeta o uso pessoal, mas precisa ser revisto antes de publicar o app numa loja ou de
distribuir o modelo junto com ele.
