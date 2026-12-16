package br.com.m1000.tarefas

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path

class TarefasTest {

    private lateinit var caminho: Path
    private lateinit var lista: ListaTarefas

    @BeforeEach
    fun setUp() {
        val dir = Files.createTempDirectory("tarefas-test")
        caminho = dir.resolve("tarefas.txt")
        lista = ListaTarefas(caminho)
    }

    @Test
    fun `adicionar cria tarefa pendente`() {
        val tarefa = lista.adicionar("Estudar Kotlin", "alta", 60)
        assertEquals(1L, tarefa.id)
        assertEquals("ALTA", tarefa.prioridade)
        assertEquals(Status.PENDENTE, tarefa.status)
        assertNull(tarefa.concluidaEm)
        assertEquals(1, lista.listar().size)
    }

    @Test
    fun `adicionar valida titulo prioridade e estimativa`() {
        assertThrows(IllegalArgumentException::class.java) { lista.adicionar(" ", "ALTA", 10) }
        assertThrows(IllegalArgumentException::class.java) { lista.adicionar("X", "URGENTE", 10) }
        assertThrows(IllegalArgumentException::class.java) { lista.adicionar("X", "ALTA", 0) }
        assertThrows(IllegalArgumentException::class.java) { lista.adicionar("X", "ALTA", -5) }
        assertThrows(IllegalArgumentException::class.java) { lista.adicionar("X", "ALTA", 10001) }
    }

    @Test
    fun `concluir muda status e reabrir volta`() {
        val tarefa = lista.adicionar("Ler documentação", "MEDIA", 30)
        val concluida = lista.concluir(tarefa.id)
        assertEquals(Status.CONCLUIDA, concluida.status)
        assertNotNull(concluida.concluidaEm)

        assertThrows(IllegalArgumentException::class.java) { lista.concluir(tarefa.id) }

        val reaberta = lista.reabrir(tarefa.id)
        assertEquals(Status.PENDENTE, reaberta.status)
        assertNull(reaberta.concluidaEm)
        assertThrows(IllegalArgumentException::class.java) { lista.reabrir(tarefa.id) }
    }

    @Test
    fun `resumo conta status e minutos`() {
        lista.adicionar("A", "ALTA", 60)
        val b = lista.adicionar("B", "BAIXA", 30)
        lista.adicionar("C", "MEDIA", 15)
        lista.concluir(b.id)

        val resumo = lista.resumir()
        assertEquals(3, resumo.total)
        assertEquals(1, resumo.concluidas)
        assertEquals(2, resumo.pendentes)
        assertEquals(75, resumo.minutosPendentes)
        assertEquals(30, resumo.minutosConcluidos)
    }

    @Test
    fun `remover apaga e id inexistente falha`() {
        val tarefa = lista.adicionar("Temporária", "BAIXA", 10)
        lista.remover(tarefa.id)
        assertTrue(lista.listar().isEmpty())
        assertThrows(IllegalArgumentException::class.java) { lista.remover(999L) }
        assertThrows(IllegalArgumentException::class.java) { lista.concluir(999L) }
    }

    @Test
    fun `persistencia em arquivo temporario com escape`() {
        lista.adicionar("Revisar | pipes e \\ barra", "ALTA", 45)

        val recarregada = ListaTarefas(caminho)
        assertEquals(1, recarregada.listar().size)
        assertEquals("Revisar | pipes e \\ barra", recarregada.listar()[0].titulo)
        assertEquals(2L, recarregada.adicionar("Outra", "BAIXA", 5).id)
    }

    @Test
    fun `agruparPorStatus usa ordem canonica inclui vazios e conta`() {
        val grupos = agruparPorStatus(
            listOf(
                tarefa(2L, Status.CONCLUIDA),
                tarefa(1L, Status.PENDENTE),
                tarefa(3L, Status.PENDENTE)
            )
        )
        assertEquals(listOf(Status.PENDENTE, Status.CONCLUIDA), grupos.map { it.status })
        assertEquals(2, grupos[0].total)
        assertEquals(listOf(1L, 3L), grupos[0].tarefas.map { it.id })
        assertEquals(1, grupos[1].total)
        assertEquals(listOf(2L), grupos[1].tarefas.map { it.id })

        val soPendentes = agruparPorStatus(listOf(tarefa(1L, Status.PENDENTE)))
        assertEquals(0, soPendentes[1].total)
        assertTrue(soPendentes[1].tarefas.isEmpty())

        val vazios = agruparPorStatus(emptyList())
        assertEquals(listOf(Status.PENDENTE, Status.CONCLUIDA), vazios.map { it.status })
        assertEquals(listOf(0, 0), vazios.map { it.total })
    }

    @Test
    fun `agruparPorStatus ordena por prioridade criadaEm e id`() {
        val tarefas = listOf(
            tarefa(5L, Status.PENDENTE, "BAIXA", "2026-01-01T00:00:00Z"),
            tarefa(3L, Status.PENDENTE, "ALTA", "2026-01-03T00:00:00Z"),
            tarefa(1L, Status.PENDENTE, "MEDIA", "2026-01-01T00:00:00Z"),
            tarefa(4L, Status.PENDENTE, "ALTA", "2026-01-02T00:00:00Z"),
            tarefa(2L, Status.PENDENTE, "ALTA", "2026-01-02T00:00:00Z")
        )
        val grupo = agruparPorStatus(tarefas)[0]
        assertEquals(listOf(2L, 4L, 3L, 1L, 5L), grupo.tarefas.map { it.id })
    }

    @Test
    fun `agruparPorStatus mantem status desconhecido em grupo extra no fim`() {
        val grupos = agruparPorStatus(
            listOf(
                tarefa(9L, "EM_ANDAMENTO"),
                tarefa(1L, Status.PENDENTE)
            )
        )
        assertEquals(
            listOf(Status.PENDENTE, Status.CONCLUIDA, "EM_ANDAMENTO"),
            grupos.map { it.status }
        )
        assertEquals(1, grupos[2].total)
        assertEquals(9L, grupos[2].tarefas[0].id)
    }

    @Test
    fun `quadro agrupa tarefas pela lista`() {
        lista.adicionar("A", "ALTA", 60)
        val b = lista.adicionar("B", "BAIXA", 30)
        lista.concluir(b.id)

        val grupos = lista.quadro()
        assertEquals(listOf(Status.PENDENTE, Status.CONCLUIDA), grupos.map { it.status })
        assertEquals(listOf(1L), grupos[0].tarefas.map { it.id })
        assertEquals(listOf(2L), grupos[1].tarefas.map { it.id })
        assertEquals(1, grupos[1].total)
    }

    @Test
    fun `listarPorStatus filtra sem reordenar e ignora caixa`() {
        lista.adicionar("Baixa primeiro", "BAIXA", 10)
        lista.adicionar("Alta depois", "ALTA", 10)
        val concluida = lista.adicionar("Concluida", "MEDIA", 10)
        lista.concluir(concluida.id)

        assertEquals(listOf(1L, 2L), lista.listarPorStatus("pendente").map { it.id })
        assertEquals(listOf(3L), lista.listarPorStatus(Status.CONCLUIDA).map { it.id })
        assertEquals(listOf(1L, 2L), filtrarPorStatus(lista.listar(), "PENDENTE").map { it.id })
        assertTrue(filtrarPorStatus(emptyList(), "PENDENTE").isEmpty())
    }

    @Test
    fun `filtro por status invalido falha mesmo sem tarefas`() {
        assertThrows(IllegalArgumentException::class.java) { lista.listarPorStatus("EM_ANDAMENTO") }
        assertThrows(IllegalArgumentException::class.java) { filtrarPorStatus(emptyList(), "xyz") }
        assertThrows(IllegalArgumentException::class.java) { Status.normalizar(" ") }
        assertEquals(Status.CONCLUIDA, Status.normalizar(" concluida "))
    }

    private fun tarefa(
        id: Long,
        status: String,
        prioridade: String = "MEDIA",
        criadaEm: String = "2026-01-01T00:00:00Z"
    ): Tarefa = Tarefa(
        id = id,
        titulo = "Tarefa $id",
        prioridade = prioridade,
        status = status,
        estimativaMinutos = 10,
        criadaEm = criadaEm,
        concluidaEm = null
    )
}
