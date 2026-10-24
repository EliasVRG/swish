package com.elias.swish.ui

/**
 * As telas do app. Cada uma sabe para onde o botão voltar leva (parent),
 * o que basta para este fluxo linear sem precisar de uma biblioteca de navegação.
 */
enum class Screen(val parent: Screen?) {
    Home(parent = null),
    History(parent = Home),
    Setup(parent = Home),
    Recording(parent = Setup),
    Summary(parent = Home);

    /** Início e Histórico mostram a barra inferior; as telas do treino ocupam a tela toda. */
    val showsBottomBar: Boolean get() = this == Home || this == History
}
