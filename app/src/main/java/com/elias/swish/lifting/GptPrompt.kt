package com.elias.swish.lifting

/**
 * O pedido para colar no GPT (ou em outra IA) e receber o programa no formato que o app importa.
 * O mesmo texto está no README; se mudar aqui, mude lá também.
 */
const val GPT_PROMPT = """Monte meu programa de treino e responda SÓ com um JSON neste formato, sem texto antes ou depois:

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
- Se eu mandar treinos feitos exportados pelo app, cada série traz "feito" com o que fiz e, às vezes, "rir" (quantas reps ainda sobravam: 0 = falha, 4 = 4 ou mais). Use isso para ajustar as cargas."""
