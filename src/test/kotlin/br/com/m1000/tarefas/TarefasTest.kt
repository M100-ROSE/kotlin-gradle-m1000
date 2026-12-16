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
}
