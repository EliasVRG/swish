package com.elias.swish.lifting

/**
 * O pedido para colar no GPT (ou em outra IA) e receber o treino no formato que o app importa.
 * O mesmo texto está no README; se mudar aqui, mude lá também.
 */
const val GPT_PROMPT = """Monte meu treino e responda SÓ com um JSON neste formato, sem texto antes ou depois:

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
- Um treino por JSON. Se forem vários treinos (A, B, C), mande um JSON separado para cada."""
