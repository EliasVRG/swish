package com.elias.swish.ui.lifting

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.elias.swish.data.HowToResult
import com.elias.swish.data.ProgramStatus
import com.elias.swish.data.SavedProgram
import com.elias.swish.data.SavedWorkout
import com.elias.swish.data.WgerRepository
import com.elias.swish.data.WorkoutLog
import com.elias.swish.data.db.SwishDatabase
import com.elias.swish.lifting.Countdown
import com.elias.swish.lifting.Exercise
import com.elias.swish.lifting.ImportParseResult
import com.elias.swish.lifting.ProgramJson
import com.elias.swish.lifting.ProgramPlan
import com.elias.swish.lifting.Workout
import com.elias.swish.lifting.WorkoutJson
import com.elias.swish.lifting.WorkoutReport
import com.elias.swish.lifting.WorkoutRun
import com.elias.swish.lifting.problem
import com.elias.swish.lifting.tidied
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/** Um treino guardado no banco, já lido do JSON. [id] é a linha no banco; [programId], o programa do plano. */
data class StoredWorkout(val id: Long, val workout: Workout, val programId: Long? = null)

/** Um programa com os treinos dele, na ordem da divisão. */
data class StoredProgram(
    val id: Long,
    val name: String,
    val goal: String?,
    val status: ProgramStatus,
    val createdAt: LocalDateTime,
    val workouts: List<StoredWorkout>,
    /** Duração prevista do ciclo, em semanas, ou null. */
    val weeks: Int? = null,
    /** Quantos treinos feitos estão ligados a este programa. */
    val sessions: Int = 0,
    /** Quando foi o último treino feito neste programa, ou null. */
    val lastSession: LocalDateTime? = null,
) {
    val isActive: Boolean get() = status == ProgramStatus.Active

    /** O programa no formato de importação ("swish-programa/1"). */
    fun toJson(): String = ProgramJson.encode(ProgramPlan(name, workouts.map { it.workout }, goal, weeks))
}

/** Os programas e os planos sem programa (só existem se algo escapou da migração). */
private data class Plans(val programs: List<StoredProgram>, val orphans: List<StoredWorkout>)

/** Um plano sendo editado: como estava ([original]), como está ([draft]) e o erro que impede salvar. */
data class WorkoutEdit(val id: Long, val original: Workout, val draft: Workout, val error: String? = null) {
    val changed: Boolean get() = draft != original
}

/** O "Como fazer" aberto: o exercício, o termo buscado e o resultado (null enquanto busca). */
data class HowToState(val exerciseName: String, val term: String, val result: HowToResult? = null)

/**
 * O estado da aba Musculação: os planos importados, os treinos feitos e o treino em andamento
 * com os cronômetros. Fica separado do SwishViewModel, que cuida do arremesso.
 * Como o ViewModel sobrevive quando o celular gira, o descanso não zera.
 */
class LiftingViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SwishDatabase.get(application)
    private val dao = db.workoutDao()
    private val wger = WgerRepository(application)

    /** Se a lista abre em Feitos (depois de terminar um treino) ou em Treinos. Fica aqui para sobreviver à troca de tela. */
    var listShowsDone by mutableStateOf(false)

    /** Os programas com os planos de cada um. Planos na ordem da divisão (A, B, C...); os sem "ordem" vêm depois, o mais novo primeiro. */
    private val plans: StateFlow<Plans> = combine(dao.observePrograms(), dao.observeWorkouts(), dao.observeLogs()) { programRows, workoutRows, logRows ->
        val logsByProgram = logRows.filter { it.programId != null }.groupBy { it.programId }
        val all = workoutRows
            .map { StoredWorkout(it.id, WorkoutJson.decodeStored(it.json), it.programId) }
            .sortedWith(compareBy(Workout.BY_ORDER) { it.workout })
        val ids = programRows.map { it.id }.toSet()
        Plans(
            programs = programRows.map { p ->
                val done = logsByProgram[p.id].orEmpty()
                StoredProgram(
                    p.id, p.name, p.notes, p.status, p.createdAt, all.filter { it.programId == p.id },
                    weeks = p.weeks, sessions = done.size, lastSession = done.maxOfOrNull { it.performedAt },
                )
            },
            orphans = all.filter { it.programId == null || it.programId !in ids },
        )
    }
        .flowOn(Dispatchers.Default) // ler o JSON fora da thread da tela
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Plans(emptyList(), emptyList()))

    /** Todos os programas: o ativo primeiro, depois os outros e por último os arquivados, cada grupo do mais novo ao mais antigo. */
    val programs: StateFlow<List<StoredProgram>> = plans
        .map { p -> p.programs.sortedBy { it.status.ordinal } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** O programa ativo, ou null se nenhum estiver ativo. */
    val activeProgram: StateFlow<StoredProgram?> = plans
        .map { p -> p.programs.firstOrNull { it.isActive } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Os treinos do programa ativo: são eles que aparecem em Treinos e montam a Agenda. */
    val workouts: StateFlow<List<StoredWorkout>> = plans
        .map { p -> p.programs.firstOrNull { it.isActive }?.workouts.orEmpty() + p.orphans }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Treinos feitos, o mais recente primeiro. Cada um com o nome do programa da época. */
    val logs: StateFlow<List<StoredWorkout>> = dao.observeLogs()
        .map { rows ->
            rows.map {
                val workout = WorkoutJson.decodeStored(it.json)
                StoredWorkout(it.id, workout.copy(program = it.programName ?: workout.program), it.programId)
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Lê o texto colado e, se estiver certo, guarda. Devolve o resultado para a tela fechar a
     * folha ou mostrar o erro. O banco guarda o JSON reescrito pelo app (sem o texto em volta,
     * já validado), não o texto colado.
     *
     * - Programa ("swish-programa/1"): vira um programa novo, que passa a ser o ativo. O que
     *   estava ativo continua guardado em Programas, com os treinos dele.
     * - Treino só ("swish-treino/1"): entra no programa ativo. Sem programa ativo, cria
     *   "Meu programa" para ele.
     */
    fun importText(text: String): ImportParseResult {
        val result = ProgramJson.parse(text)
        val now = LocalDateTime.now()
        when (result) {
            is ImportParseResult.Program -> viewModelScope.launch {
                db.withTransaction {
                    dao.deactivatePrograms()
                    val plan = result.plan
                    val id = dao.insertProgram(SavedProgram(name = plan.name, notes = plan.goal, status = ProgramStatus.Active, createdAt = now, weeks = plan.weeks))
                    plan.workouts.forEach { insertPlan(it, id, now) }
                }
            }
            is ImportParseResult.Single -> viewModelScope.launch {
                db.withTransaction { insertPlan(result.workout, activeProgramId(now), now) }
            }
            is ImportParseResult.Error -> Unit
        }
        return result
    }

    private suspend fun insertPlan(workout: Workout, programId: Long, now: LocalDateTime) {
        dao.insertWorkout(SavedWorkout(name = workout.name, json = WorkoutJson.encode(workout), importedAt = now, programId = programId))
    }

    /** O id do programa ativo; se não houver, cria "Meu programa" (e põe nele os treinos soltos). */
    private suspend fun activeProgramId(now: LocalDateTime): Long =
        dao.activeProgram()?.id
            ?: dao.insertProgram(SavedProgram(name = DEFAULT_PROGRAM_NAME, status = ProgramStatus.Active, createdAt = now))
                .also { dao.adoptOrphanWorkouts(it) }

    // ---------- Programas ----------

    /** Ativa um programa; o que estava ativo fica guardado (Inativo). */
    fun activateProgram(id: Long) {
        viewModelScope.launch {
            db.withTransaction {
                dao.deactivatePrograms()
                dao.setProgramStatus(id, ProgramStatus.Active)
            }
        }
    }

    /** Arquiva: some da troca rápida, mas fica guardado. Se era o ativo, fica sem programa ativo. */
    fun archiveProgram(id: Long) {
        viewModelScope.launch { dao.setProgramStatus(id, ProgramStatus.Archived) }
    }

    /** Tira do arquivo, como Inativo. */
    fun unarchiveProgram(id: Long) {
        viewModelScope.launch { dao.setProgramStatus(id, ProgramStatus.Inactive) }
    }

    fun renameProgram(id: Long, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { dao.renameProgram(id, clean) }
    }

    /**
     * Exclui o programa e os planos dele. Os treinos feitos ficam todos em Feitos, com o nome
     * do programa da época: o histórico nunca é apagado junto.
     */
    fun deleteProgram(id: Long) {
        viewModelScope.launch {
            db.withTransaction {
                dao.deleteWorkoutsOf(id)
                dao.detachLogsFrom(id)
                dao.deleteProgram(id)
            }
        }
    }

    fun deleteWorkout(id: Long) {
        viewModelScope.launch { dao.deleteWorkout(id) }
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch { dao.deleteLog(id) }
    }

    // ---------- Edição de um plano ----------

    var edit by mutableStateOf<WorkoutEdit?>(null)
        private set

    fun startEdit(stored: StoredWorkout) {
        edit = WorkoutEdit(stored.id, stored.workout, stored.workout)
    }

    /** Cada mexida na tela de edição passa por aqui; o erro some até a próxima tentativa de salvar. */
    fun changeDraft(change: (Workout) -> Workout) {
        edit = edit?.let { it.copy(draft = change(it.draft), error = null) }
    }

    /** Salva se estiver tudo certo e devolve true; senão mostra o problema na tela e devolve false. */
    fun saveEdit(): Boolean {
        val current = edit ?: return false
        val workout = current.draft.tidied()
        workout.problem()?.let {
            edit = current.copy(error = it)
            return false
        }
        viewModelScope.launch { dao.updateWorkout(current.id, workout.name, WorkoutJson.encode(workout)) }
        edit = null
        return true
    }

    fun cancelEdit() {
        edit = null
    }

    // ---------- Treino em andamento ----------

    /** O treino aberto, ou null fora dele. */
    var run by mutableStateOf<WorkoutRun?>(null)
        private set

    /** O cronômetro que cobre a tela (descanso, preparação, isometria), ou null. */
    var countdown by mutableStateOf<Countdown?>(null)
        private set

    /** O relógio que a tela usa para o tempo restante; atualiza 5 vezes por segundo durante um cronômetro. */
    var now by mutableLongStateOf(clock())
        private set

    private var ticker: Job? = null

    // Bipes pelo volume de mídia, o mesmo da música: se você treina de fone, o bipe vai para o fone.
    // Alguns aparelhos recusam criar o ToneGenerator; aí o treino só fica sem som.
    private val tones: ToneGenerator? = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 90) }.getOrNull()

    /** O programa do treino em andamento, para o treino feito guardar de onde veio. */
    private var runProgramId: Long? = null

    fun startWorkout(stored: StoredWorkout) {
        val program = plans.value.programs.firstOrNull { it.id == stored.programId }
        runProgramId = program?.id
        run = WorkoutRun.start(stored.workout.asPlan().copy(program = program?.name), LocalDateTime.now())
        show(null)
    }

    /** Ajustes e navegação, que não disparam cronômetro: reps, peso, tempo, trocar de exercício. */
    fun edit(change: (WorkoutRun) -> WorkoutRun) {
        run = run?.let(change)
    }

    /** Marca ou desmarca uma série de reps. Marcar começa o descanso, que pergunta o RIR dessa série. */
    fun toggleSet(set: Int) {
        val current = run ?: return
        val marking = !current.exercise.sets[set].isDone
        run = current.toggleDone(set)
        if (marking) {
            beep(ToneGenerator.TONE_PROP_BEEP)
            startRest(rirFor = current.exerciseIndex to set)
        }
    }

    /** Anota (ou apaga, com null) o RIR de uma série feita. */
    fun setRir(exercise: Int, set: Int, rir: Int?) {
        run = run?.setRir(exercise, set, rir)
    }

    /** Série por tempo: 3 s de preparação e depois o "Segura!". */
    fun startTimedSet(set: Int) {
        val current = run ?: return
        if (current.exercise.sets[set].isDone) return
        beep(ToneGenerator.TONE_PROP_BEEP)
        show(
            Countdown.Prep(
                endsAt = clock() + Countdown.PREP_SECONDS * 1_000L,
                exercise = current.exerciseIndex,
                set = set,
                holdSeconds = current.draft(set).seconds,
            ),
        )
    }

    fun adjustRest(deltaSeconds: Int) {
        (countdown as? Countdown.Rest)?.let { show(it.adjust(deltaSeconds, clock())) }
    }

    /** Pular o descanso, ou cancelar a preparação ou a isometria (a série continua por fazer). */
    fun dismissCountdown() = show(null)

    /** "Parei aqui": fecha a isometria com o tempo que você segurou. */
    fun stopHold() {
        val hold = countdown as? Countdown.Hold ?: return
        completeHold(hold, hold.heldSeconds(clock()))
    }

    /** Termina o treino, guarda em Feitos (se pelo menos uma série foi feita) e abre o resumo. */
    fun finishWorkout() {
        val current = run ?: return
        val done = current.finish(LocalDateTime.now())
        if (done.doneSets > 0) {
            viewModelScope.launch {
                dao.insertLog(
                    WorkoutLog(
                        name = done.name,
                        performedAt = done.performedAt!!,
                        json = WorkoutJson.encode(done),
                        programId = runProgramId,
                        programName = done.program,
                    ),
                )
            }
            listShowsDone = true
        }
        leaveWorkout()
        summary = done
    }

    /** Sai sem guardar. */
    fun leaveWorkout() {
        show(null)
        run = null
    }

    // ---------- Resumo e exportação ----------

    /** O treino feito mostrado no resumo: o que acabou de terminar ou um aberto em Feitos. */
    var summary by mutableStateOf<Workout?>(null)
        private set

    fun openSummary(done: Workout) {
        summary = done
    }

    fun closeSummary() {
        summary = null
    }

    /** Grava o JSON do treino feito no arquivo que você escolheu no seletor do Android. */
    fun saveJson(uri: Uri, workout: Workout, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)!!.use {
                        it.write(WorkoutJson.encode(workout).toByteArray())
                    }
                }.isSuccess
            }
            onDone(ok)
        }
    }

    // ---------- Relatório ----------

    /**
     * O CSV com os planos de todos os programas (o ativo primeiro, cada um na ordem da divisão)
     * e todos os treinos feitos, lido direto do banco.
     */
    private suspend fun reportCsv(): String = withContext(Dispatchers.Default) {
        val programs = dao.observePrograms().first().sortedBy { it.status.ordinal }
        val rows = dao.observeWorkouts().first()
        val plans = programs.flatMap { p ->
            rows.filter { it.programId == p.id }
                .map { WorkoutJson.decodeStored(it.json).copy(program = p.name) }
                .sortedWith(Workout.BY_ORDER)
        } + rows.filter { r -> programs.none { it.id == r.programId } }.map { WorkoutJson.decodeStored(it.json) }
        val done = dao.observeLogs().first().map {
            val workout = WorkoutJson.decodeStored(it.json)
            workout.copy(program = it.programName ?: workout.program)
        }
        WorkoutReport.csv(plans, done)
    }

    /** Grava o relatório no arquivo que você escolheu no seletor do Android. */
    fun saveReport(uri: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = runCatching {
                val csv = reportCsv()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)!!.use { it.write(csv.toByteArray()) }
                }
            }.isSuccess
            onDone(ok)
        }
    }

    /**
     * Gera o relatório num arquivo temporário (cache/relatorios) e devolve o endereço dele
     * para o compartilhar do Android, ou null se deu erro. O FileProvider deixa só o app que
     * você escolher ler esse arquivo. O Android apaga o cache sozinho quando precisa de espaço.
     */
    fun shareReport(onReady: (Uri?) -> Unit) {
        viewModelScope.launch {
            val uri = runCatching {
                val csv = reportCsv()
                val app = getApplication<Application>()
                withContext(Dispatchers.IO) {
                    val dir = File(app.cacheDir, "relatorios").apply { mkdirs() }
                    val file = File(dir, WorkoutReport.fileName(LocalDate.now())).apply { writeText(csv) }
                    FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                }
            }.getOrNull()
            onReady(uri)
        }
    }

    // ---------- Como fazer (wger) ----------

    var howTo by mutableStateOf<HowToState?>(null)
        private set

    private var howToJob: Job? = null

    /** Busca pelo campo "busca" (nome em inglês); sem ele, tenta o nome do exercício. */
    fun openHowTo(exercise: Exercise) {
        val term = exercise.search ?: exercise.name
        howTo = HowToState(exercise.name, term)
        howToJob?.cancel()
        howToJob = viewModelScope.launch {
            val result = wger.howTo(term)
            howTo = howTo?.takeIf { it.term == term }?.copy(result = result)
        }
    }

    fun closeHowTo() {
        howToJob?.cancel()
        howTo = null
    }

    /** Começa o descanso do exercício da tela. [rirFor] (exercício, série) faz o descanso perguntar o RIR dessa série. */
    private fun startRest(rirFor: Pair<Int, Int>? = null) {
        val current = run ?: return
        val seconds = current.workout.restFor(current.exercise)
        show(
            Countdown.Rest(
                endsAt = clock() + seconds * 1_000L,
                totalSeconds = seconds,
                rirExercise = rirFor?.first,
                rirSet = rirFor?.second,
            ),
        )
    }

    private fun completeHold(hold: Countdown.Hold, seconds: Int) {
        run = run?.completeTimed(hold.exercise, hold.set, seconds)
        beep(ToneGenerator.TONE_PROP_BEEP2)
        startRest()
    }

    private fun show(next: Countdown?) {
        now = clock()
        countdown = next
        if (next != null && ticker?.isActive != true) {
            ticker = viewModelScope.launch {
                while (true) {
                    val c = countdown ?: break
                    now = clock()
                    if (now >= c.endsAt) onCountdownEnd(c)
                    delay(200)
                }
            }
        }
    }

    private fun onCountdownEnd(ended: Countdown) {
        when (ended) {
            is Countdown.Rest -> {
                beep(ToneGenerator.TONE_PROP_BEEP2)
                show(null)
            }
            is Countdown.Prep -> {
                beep(ToneGenerator.TONE_PROP_ACK)
                show(
                    Countdown.Hold(
                        startedAt = now,
                        endsAt = now + ended.holdSeconds * 1_000L,
                        exercise = ended.exercise,
                        set = ended.set,
                        totalSeconds = ended.holdSeconds,
                    ),
                )
            }
            is Countdown.Hold -> completeHold(ended, ended.totalSeconds)
        }
    }

    private fun beep(tone: Int) {
        tones?.startTone(tone, 200)
    }

    override fun onCleared() {
        tones?.release()
    }

    private companion object {
        const val DEFAULT_PROGRAM_NAME = "Meu programa"

        fun clock(): Long = SystemClock.elapsedRealtime()
    }
}
