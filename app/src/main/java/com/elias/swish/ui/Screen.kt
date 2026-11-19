package com.elias.swish.ui

/** As abas da barra inferior. Cada uma começa numa tela própria (root). */
enum class Tab {
    Shots,
    Lifting,
    Agenda;

    val root: Screen
        get() = when (this) {
            Shots -> Screen.Home
            Lifting -> Screen.Workouts
            Agenda -> Screen.Agenda
        }
}

/**
 * As telas do app. Cada uma sabe para onde o botão voltar leva (parent) e a qual aba
 * pertence, o que basta para este fluxo sem precisar de uma biblioteca de navegação.
 */
enum class Screen(val parent: Screen?, val tab: Tab) {
    // Aba Arremesso
    Home(parent = null, tab = Tab.Shots),
    History(parent = Home, tab = Tab.Shots),
    Setup(parent = Home, tab = Tab.Shots),
    Recording(parent = Setup, tab = Tab.Shots),
    // Sem pai: do Resumo só se sai pelos botões Salvar ou Descartar, para não perder o treino sem querer.
    Summary(parent = null, tab = Tab.Shots),

    // Aba Musculação. Voltar daqui leva ao início do Arremesso, como nos apps com abas do Android.
    Workouts(parent = Home, tab = Tab.Lifting),
    // O voltar daqui é tratado pela própria tela, que pergunta antes de sair do treino.
    WorkoutInProgress(parent = Workouts, tab = Tab.Lifting),
    // Resumo de um treino feito: o que acabou de terminar ou um aberto em Feitos.
    WorkoutSummary(parent = Workouts, tab = Tab.Lifting),
    // Edição de um plano. O voltar é tratado pela tela, que pergunta antes de descartar.
    WorkoutEdit(parent = Workouts, tab = Tab.Lifting),

    // Aba Agenda: a semana e a ofensiva. Voltar daqui também leva ao início do Arremesso.
    Agenda(parent = Home, tab = Tab.Agenda);

    /** As telas de lista mostram a barra inferior; as telas de treino ocupam a tela toda. */
    val showsBottomBar: Boolean get() = this == Home || this == History || this == Workouts || this == Agenda
}
