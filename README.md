# Swish

App Android para treinar. Tem duas abas:

- **Arremesso:** filma o treino de arremesso de basquete, conta sozinho quantos arremessos e
  quantas cestas você fez e guarda as estatísticas de cada treino.
- **Musculação:** roda programas de academia (treinos A, B, C...) montados no GPT e importados
  como JSON, com séries, descanso automático, exercícios por tempo, RIR e histórico por exercício.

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

- **Programas:** um programa junta os treinos de uma fase (A, B, C), como "Hipertrofia ABC –
  dezembro". Você gera o programa inteiro no GPT e cola um JSON só (veja
  [Como colocar um programa de musculação](#como-colocar-um-programa-de-musculação)). Só um
  programa fica ativo: é ele que aparece em Treinos e monta a Agenda. Em **Programas** (no
  cartão do topo de Treinos, com o período e as sessões feitas) dá para ativar outro, renomear, exportar o JSON, arquivar e apagar.
  Apagar um programa tira os treinos dele, mas **nunca** os treinos já feitos: cada treino feito
  guarda a foto do que foi feito naquele dia e o nome do programa da época.
- **Séries com reps e peso:** botões − e + (1 rep, 2,5 kg) ou toque no número para digitar.
  Séries diferentes no mesmo exercício são permitidas (pirâmide).
- **Descanso automático:** marcar a série começa o descanso em tela cheia, com −15 s, +15 s e
  Pular descanso. Bipe no fim.
- **Exercícios por tempo:** prancha e outras isometrias começam com 3 s de "Prepare-se" e
  depois contam o "Segura!". Dá para parar antes e marcar o tempo que você segurou.
- **RIR:** depois de cada série de reps, o descanso pergunta "Quantas reps ainda sobravam?",
  com 0 (falha), 1 (muito difícil), 2 (difícil, mas controlado), 3 (moderado) e 4+ (fácil). É opcional: dá para ignorar, e para anotar ou corrigir depois
  tocando no "RIR?" da série feita. O RIR aparece no resumo, no histórico, no JSON exportado e
  no relatório.
- **Avanço manual:** o app nunca troca de exercício sozinho. Anterior, Pular/Próximo e um chip
  por exercício para ir direto a qualquer um.
- **Como fazer:** imagem, músculos, equipamento e passo a passo vindos da wger. Fica guardado
  no celular depois da primeira vez.
- **Resumo e exportação:** minutos, séries, volume (reps × peso), o programa e o que foi feito
  em cada exercício (com o RIR). Exporta o JSON com o que você fez, pelo compartilhar do Android
  ou num arquivo.
- **Editar e apagar:** o ⋮ de cada treino abre Editar e Apagar; em Feitos, Apagar. Editar um
  treino não muda os treinos já feitos com ele.
- **Feitos:** lista dos treinos terminados; tocar abre o resumo.
- **Gráficos e histórico por exercício** (no topo de Feitos): total de treinos e de volume, o
  volume dos últimos 7 treinos e a evolução de um exercício escolhido nos chips. Um segundo
  grupo de chips troca a medida: **Carga** (maior peso do treino), **Reps** (melhor série),
  **Volume** (reps × peso do exercício), **RIR** (média do treino) ou **Tempo** (isometria).
  Embaixo, o histórico do exercício treino a treino, do mais recente ao mais antigo: data,
  treino, programa, cada série (`10×40 r2` = 10 reps com 40 kg e RIR 2), volume e RIR médio.
  Exercícios com o mesmo nome em treinos ou programas diferentes somam no mesmo histórico.
- **Relatório:** o botão Relatório, no topo da aba, exporta um CSV com os treinos cadastrados
  (de todos os programas) e todos os treinos feitos, uma linha por série (plano e feito lado a
  lado, com o volume e o RIR). Abre no Excel e no Google Planilhas; a coluna Tipo separa
  Cadastrado de Feito e a coluna Programa separa os programas. Compartilhar manda o arquivo
  (WhatsApp, Drive, e-mail); Salvar arquivo grava onde você escolher.
- **Ordem e dias:** cada treino tem a letra da divisão (A, B, C) e os dias fixos da semana,
  no JSON ou na edição. A lista segue a ordem.

### Agenda

- **Semana:** segunda a domingo, com o que está marcado em cada dia (os treinos do programa
  ativo e o Arremesso) e o que já foi feito. Hoje, tocar num item que falta começa esse treino.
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

## Como colocar um programa de musculação

Quem monta o programa é o GPT (ou outra IA), e o app importa o resultado. Depois de importado,
dá para ajustar tudo no próprio app (veja abaixo). O caminho é este:

1. No app, abra a aba **Musculação**, toque em **Importar JSON** e depois em **Copiar pedido
   para o GPT**. Ou copie o pedido abaixo.
2. No GPT, cole o pedido e escreva embaixo o que você quer. Por exemplo: "Programa ABC de
   hipertrofia, nível intermediário, posso treinar seg, ter, qui e sex, cargas para quem faz
   supino com 40 kg".
3. Copie a resposta inteira do GPT. Se ele escrever algo antes ou depois do JSON, ou puser o
   JSON entre crases, tudo bem: o app pega só o trecho do primeiro `{` ao último `}`.
4. Volte ao app, toque em **Colar** e depois em **Importar**. O programa entra com todos os
   treinos, já nos dias da semana, e vira o programa ativo. O programa que estava ativo fica
   guardado em **Programas**. Se tiver algum erro, o app diz onde, por exemplo
   `Treino 2 ("Treino B"): Exercício 2 ("Remada"), série 3: falta "reps".` Peça ao GPT para
   corrigir, ou corrija no próprio campo.

Um treino avulso no formato antigo (`swish-treino/1`) também é aceito: ele entra no programa
ativo. Sem nenhum programa, o app cria "Meu programa" para ele.

Para mudar um treino depois de importado, toque no ⋮ do cartão e escolha **Editar**: dá
para trocar nome, descanso, ordem, dias da semana e tipo dos exercícios, peso do corpo, séries,
reps, peso e tempo. No mesmo menu, **Apagar** tira o treino do programa. Em Feitos, o ⋮ apaga um
treino feito. Para trocar, renomear, arquivar ou apagar o programa inteiro, toque em
**Programas** no cartão do topo de Treinos.

Os dias do Arremesso não vêm de JSON: escolha no cartão **Dias de arremesso**, na tela inicial
da aba Arremesso.

### O pedido para o GPT

O mesmo texto está em `app/src/main/java/com/elias/swish/lifting/GptPrompt.kt`. Se mudar um,
mude o outro.

```text
Monte meu programa de treino e responda SÓ com um JSON neste formato, sem texto antes ou depois:

{
  "formato": "swish-programa/1",
  "nome": "Hipertrofia ABC – ...",
  "objetivo": "hipertrofia",
  "duracao_semanas": 4,
  "dias_disponiveis": ["seg", "ter", "qui", "sex"],
  "treinos": [
    {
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
  ]
}

Regras:
- Um objeto em "treinos" para cada treino da divisão (A, B, C...), todos no mesmo JSON.
- "ordem" é a letra do treino na divisão. O app faz os treinos nessa ordem.
- "dias" são os dias da semana de cada treino: "seg", "ter", "qua", "qui", "sex", "sab", "dom". Distribua os treinos pelos dias que eu disser que posso treinar. Se não puser "dias" em nenhum treino, o app distribui sozinho pelos "dias_disponiveis", em rodízio.
- "tipo" é "reps" (repetições e peso) ou "tempo" (isometria, como prancha).
- Para "tempo", cada série é { "tempo_s": 45 }.
- Uma entrada em "series" para cada série. Séries com reps ou peso diferentes são permitidas.
- "peso_kg": null quando for peso do corpo.
- "busca" é o nome mais comum do exercício em inglês (ex.: "bench press").
- "objetivo", "duracao_semanas" e "dias_disponiveis" são opcionais.
- Se eu mandar treinos feitos exportados pelo app, cada série traz "feito" com o que fiz e, às vezes, "rir" (quantas reps ainda sobravam: 0 = falha, 4 = 4 ou mais). Use isso para ajustar as cargas.
```

### O formato `swish-programa/1`

| Campo | Obrigatório | O que é |
|---|---|---|
| `formato` | não | `"swish-programa/1"`. Sem ele, o app reconhece o programa pela lista `treinos`. |
| `nome` | sim | Nome do programa. |
| `objetivo` | não | Texto livre, aparece embaixo do nome ("hipertrofia", "força"...). |
| `duracao_semanas` | não | Duração do ciclo. O cartão do programa ativo mostra o período, como "10 dez. – 7 jan. · 4 semanas". |
| `dias_disponiveis` | não | Dias em que você pode treinar, como `["seg", "ter", "qui", "sex"]`. Só é usado se nenhum treino tiver `dias`: aí o app distribui os treinos em rodízio, na ordem da divisão (A, B, C e seg a sex vira seg A, ter B, qua C, qui A, sex B). Treinos que sobrarem ficam sem dia. |
| `treinos` | sim | Lista com pelo menos um treino, cada um no formato `swish-treino/1` abaixo (o `formato` de cada treino não é preciso). Se nenhum treino tiver `ordem`, eles ganham A, B, C na ordem da lista. |

### O formato `swish-treino/1`

É o formato de cada treino dentro do programa, e também o de um treino avulso.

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

No resumo, **Compartilhar** e **Salvar arquivo** exportam o treino feito no formato
`swish-treino/1`, com estes campos a mais:

- `executado_em`: data e hora de início, como `"2026-10-29T18:30"`;
- `duracao_min`: duração em minutos;
- `programa`: o nome do programa em que o treino foi feito;
- `feito` em cada série: o que você fez de verdade (`{ "reps": 8, "peso_kg": 42.5 }` ou
  `{ "tempo_s": 38 }`), ou `null` se a série foi pulada;
- `rir` dentro do `feito` (opcional, só em séries de reps): quantas reps ainda sobravam, de 0
  (falha) a 4 (4 ou mais), como `{ "reps": 8, "peso_kg": 42.5, "rir": 1 }`. Só aparece se você
  anotou.

Dá para mandar esse arquivo de volta para o GPT e pedir o próximo treino com base no que você
fez. Também dá para importá-lo de novo no app: ele volta como plano, sem os campos acima.

Em **Programas**, o ⋮ de cada programa tem **Exportar JSON**, que gera o programa inteiro no
formato `swish-programa/1` (só os planos, sem o que foi feito), pronto para importar de novo ou
para pedir ajustes ao GPT.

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
├── data/            Programas e treinos salvos (entidades), números agregados, cache da wger
│   └── db/          Banco Room: database, DAOs, migração e conversores
├── detection/       Detector YOLO (LiteRT), análise de quadros, caixas e região de análise
├── lifting/         Musculação: modelo do treino, JSON do treino e do programa, treino em andamento, cronômetros, estatísticas, relatório, wger
├── schedule/        Agenda: dias da semana, semana planejada e ofensiva
├── training/        Contador de arremessos e a regra de contagem (ShotTracker)
└── ui/
    ├── agenda/      Aba Agenda: semana e ofensiva
    ├── camera/      Prévia da câmera, permissão, desenho das detecções
    ├── components/  Peças reutilizáveis: cartões, botões, área da câmera, dias da semana
    ├── format/      Formatação de datas, tempo e números
    ├── lifting/     Telas da Musculação: lista, programas, importar, treino, descanso e RIR, resumo, gráficos, como fazer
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
- **JSON dos treinos e programas:** leitura dos dois formatos, mensagens de erro apontando o
  treino, o exercício e a série, distribuição pelos dias disponíveis, ida e volta da exportação
  (com RIR e programa) e volume.
- **Treino em andamento:** ajustes das séries, marcar e desmarcar, RIR, descanso ±15 s, isometria.
- **Histórico e relatório:** carga, reps, volume e RIR por exercício ao longo dos treinos, e as
  colunas do CSV.
- **wger:** escolha do exercício certo na busca, português antes de inglês, limpeza do HTML.
- **Agenda:** dias planejados, qual treino feito marca qual planejado, ofensiva e recorde.

## Próximos passos

- [ ] Gravar um treino real com o vídeo de referência e comparar com a contagem anotada à mão.
- [ ] Ajustar os parâmetros da regra de contagem (`TrackerConfig`) com esse vídeo.
- [ ] Treinar um modelo próprio com bola, aro e tabela, para não precisar marcar o aro.
- [ ] Posição de cada arremesso na quadra e aproveitamento por zona.
- [x] Musculação: gráfico de carga por exercício ao longo das semanas.
- [x] Musculação: programas (A/B/C juntos), importação do programa inteiro, RIR e histórico por exercício.
- [ ] Musculação: trocar exercício durante o treino, exercícios unilaterais, tempo sob tensão,
  avaliações físicas.
- [ ] Musculação: **treinos opcionais com dias flexíveis.** Hoje dá para deixar um treino (como o
  D) sem dia, mas a ideia é poder escrever no JSON algo como:

  ```json
  { "ordem": "D", "opcional": true, "dias_flexiveis": ["qui", "sab"], "frequencia_semanal": 1 }
  ```

  Comportamento esperado: o treino pode ser feito em qualquer um dos dias flexíveis; a meta da
  semana fica cumprida depois de `frequencia_semanal` execuções; e, se não for feito, não
  quebra a ofensiva.
- [ ] Musculação: **unilateralidade no JSON e no volume.** Hoje um exercício unilateral é
  registrado com o total dos dois lados (16 reps para 8 de cada lado), o que funciona no treino
  mas distorce a comparação de volume. Falta diferenciar reps por lado, carga por halter e carga
  total.
- [ ] **Planejamento macro:** um macrociclo (como "Desenvolvimento atlético") com objetivos de
  longo prazo, agrupando os programas (mesociclos); dentro de cada programa, o microciclo
  semanal (A a D) e as sessões.
- [ ] **Metas de força por exercício:** uma carga ou reps alvo por exercício e quanto falta para
  chegar lá.
- [ ] **Avaliações físicas:** peso corporal, cintura, impulsão e alcance (com calculadora de
  enterrada), aceleração em 10 m e teste 5x5.
- [ ] **Trajetória de peso:** acompanhar o peso corporal ao longo do tempo, com a tendência.
- [ ] Carga esportiva e recuperação (basquete + musculação).

## Licença

Ainda não há uma licença definida para o código deste repositório.

O modelo de detecção é gerado com o [Ultralytics](https://github.com/ultralytics/ultralytics),
e tanto o Ultralytics quanto os pesos do YOLO11 são distribuídos sob AGPL-3.0. Isso não
afeta o uso pessoal, mas precisa ser revisto antes de publicar o app numa loja ou de
distribuir o modelo junto com ele.
