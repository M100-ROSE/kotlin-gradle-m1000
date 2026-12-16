package br.com.m1000.tarefas

import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant

data class Tarefa(
    val id: Long,
    val titulo: String,
    val prioridade: String,
    val status: String,
    val estimativaMinutos: Int,
    val criadaEm: String,
    val concluidaEm: String? = null
)

data class ResumoTarefas(
    val total: Int,
    val concluidas: Int,
    val pendentes: Int,
    val minutosPendentes: Int,
    val minutosConcluidos: Int
)

object Status {
    const val PENDENTE = "PENDENTE"
    const val CONCLUIDA = "CONCLUIDA"

    /** Ordem canônica do quadro: pendentes primeiro, concluídas por último. */
    val ORDEM: List<String> = listOf(PENDENTE, CONCLUIDA)

    fun normalizar(valor: String): String {
        val normalizado = valor.trim().uppercase()
        require(normalizado in ORDEM) { "Status inválido: $valor (use PENDENTE ou CONCLUIDA)" }
        return normalizado
    }
}

data class GrupoStatus(
    val status: String,
    val tarefas: List<Tarefa>
) {
    val total: Int
        get() = tarefas.size
}

private fun pesoPrioridade(prioridade: String): Int =
    when (prioridade.trim().uppercase()) {
        "ALTA" -> 3
        "MEDIA" -> 2
        "BAIXA" -> 1
        else -> 0
    }

private fun statusParaGrupo(status: String): String {
    val normalizado = status.trim().uppercase()
    return if (normalizado.isEmpty()) "DESCONHECIDO" else normalizado
}

/**
 * Agrupa tarefas por status, sem tocar na persistência (função pura).
 *
 * Grupos na ordem canônica de [Status.ORDEM] (PENDENTE, CONCLUIDA), inclusive
 * vazios, para o quadro mostrar a coluna mesmo sem tarefas. Status fora do
 * canônico (arquivo antigo/editado manualmente) viram grupos extras ao final,
 * em ordem alfabética, em vez de serem descartados.
 *
 * Ordenação dentro de cada grupo (o projeto não tem campo de prazo):
 * prioridade ALTA > MEDIA > BAIXA (desconhecida por último), depois
 * [Tarefa.criadaEm] crescente (mais antigas primeiro), depois id crescente.
 */
fun agruparPorStatus(tarefas: List<Tarefa>): List<GrupoStatus> {
    val conhecidos = Status.ORDEM.toSet()
    val extras = tarefas
        .map { statusParaGrupo(it.status) }
        .filter { it !in conhecidos }
        .distinct()
        .sorted()
    val todosOsStatus = Status.ORDEM + extras
    return todosOsStatus.map { status ->
        val tarefasDoStatus = tarefas
            .filter { statusParaGrupo(it.status) == status }
            .sortedWith(
                compareByDescending<Tarefa> { pesoPrioridade(it.prioridade) }
                    .thenBy { it.criadaEm }
                    .thenBy { it.id }
            )
        GrupoStatus(status = status, tarefas = tarefasDoStatus)
    }
}

/**
 * Filtra por um status canônico (case-insensitive), preservando a ordem
 * original da lista. Status inválido lança [IllegalArgumentException],
 * mesmo com a lista vazia.
 */
fun filtrarPorStatus(tarefas: List<Tarefa>, status: String): List<Tarefa> {
    val statusNormalizado = Status.normalizar(status)
    return tarefas.filter { it.status.trim().uppercase() == statusNormalizado }
}

/**
 * Lista de tarefas com persistência em arquivo texto delimitado com escape
 * (mesmo formato conceitual do projeto Java): '\' e '|' escapados.
 * Linha: id|titulo|prioridade|status|estimativaMinutos|criadaEm|concluidaEm
 */
class ListaTarefas(private val caminho: Path) {

    private val itens = mutableListOf<Tarefa>()
    private var proximoId = 1L

    init {
        carregar()
    }

    fun adicionar(titulo: String, prioridade: String, estimativaMinutos: Int): Tarefa {
        val tituloLimpo = titulo.trim()
        require(tituloLimpo.isNotEmpty()) { "O título é obrigatório" }
        require(tituloLimpo.length <= 100) { "O título deve ter no máximo 100 caracteres" }
        val prioridadeNormalizada = prioridade.trim().uppercase()
        require(prioridadeNormalizada in PRIORIDADES) {
            "Prioridade inválida: use BAIXA, MEDIA ou ALTA"
        }
        require(estimativaMinutos in 1..10000) { "A estimativa deve ser entre 1 e 10000 minutos" }

        val tarefa = Tarefa(
            id = proximoId++,
            titulo = tituloLimpo,
            prioridade = prioridadeNormalizada,
            status = Status.PENDENTE,
            estimativaMinutos = estimativaMinutos,
            criadaEm = Instant.now().toString(),
            concluidaEm = null
        )
        itens.add(tarefa)
        salvar()
        return tarefa
    }

    fun listar(): List<Tarefa> = itens.toList()

    fun listarPorStatus(status: String): List<Tarefa> = filtrarPorStatus(itens, status)

    fun quadro(): List<GrupoStatus> = agruparPorStatus(itens)

    fun concluir(id: Long): Tarefa {
        val indice = indiceDe(id)
        val atual = itens[indice]
        require(atual.status != Status.CONCLUIDA) { "Tarefa $id já está concluída" }
        val atualizada = atual.copy(status = Status.CONCLUIDA, concluidaEm = Instant.now().toString())
        itens[indice] = atualizada
        salvar()
        return atualizada
    }

    fun reabrir(id: Long): Tarefa {
        val indice = indiceDe(id)
        val atual = itens[indice]
        require(atual.status == Status.CONCLUIDA) { "Tarefa $id não está concluída" }
        val atualizada = atual.copy(status = Status.PENDENTE, concluidaEm = null)
        itens[indice] = atualizada
        salvar()
        return atualizada
    }

    fun remover(id: Long) {
        val indice = indiceDe(id)
        itens.removeAt(indice)
        salvar()
    }

    fun resumir(): ResumoTarefas {
        val concluidas = itens.count { it.status == Status.CONCLUIDA }
        return ResumoTarefas(
            total = itens.size,
            concluidas = concluidas,
            pendentes = itens.size - concluidas,
            minutosPendentes = itens.filter { it.status == Status.PENDENTE }.sumOf { it.estimativaMinutos },
            minutosConcluidos = itens.filter { it.status == Status.CONCLUIDA }.sumOf { it.estimativaMinutos }
        )
    }

    private fun indiceDe(id: Long): Int {
        val indice = itens.indexOfFirst { it.id == id }
        require(indice >= 0) { "Tarefa não encontrada: $id" }
        return indice
    }

    fun salvar() {
        caminho.parent?.let { Files.createDirectories(it) }
        val linhas = itens.map {
            listOf(
                it.id.toString(),
                escapar(it.titulo),
                escapar(it.prioridade),
                escapar(it.status),
                it.estimativaMinutos.toString(),
                escapar(it.criadaEm),
                escapar(it.concluidaEm ?: "")
            ).joinToString("|")
        }
        Files.write(caminho, linhas)
    }

    fun carregar() {
        itens.clear()
        proximoId = 1L
        if (!Files.exists(caminho)) return
        for (linha in Files.readAllLines(caminho)) {
            if (linha.isBlank()) continue
            val p = dividirEscapado(linha)
            require(p.size == 7) { "Linha inválida no arquivo de dados" }
            val tarefa = Tarefa(
                id = p[0].toLong(),
                titulo = p[1],
                prioridade = p[2],
                status = p[3],
                estimativaMinutos = p[4].toInt(),
                criadaEm = p[5],
                concluidaEm = p[6].ifEmpty { null }
            )
            itens.add(tarefa)
            proximoId = maxOf(proximoId, tarefa.id + 1)
        }
    }

    companion object {
        val PRIORIDADES = setOf("BAIXA", "MEDIA", "ALTA")
    }
}

fun escapar(valor: String): String =
    valor.replace("\\", "\\\\").replace("|", "\\|")

fun dividirEscapado(linha: String): List<String> {
    val partes = mutableListOf<String>()
    val atual = StringBuilder()
    var escapado = false
    for (c in linha) {
        when {
            escapado -> {
                atual.append(c)
                escapado = false
            }
            c == '\\' -> escapado = true
            c == '|' -> {
                partes.add(atual.toString())
                atual.setLength(0)
            }
            else -> atual.append(c)
        }
    }
    if (escapado) atual.append('\\')
    partes.add(atual.toString())
    return partes
}
