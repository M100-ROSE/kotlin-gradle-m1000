package br.com.m1000.tarefas

import java.nio.file.Path
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    val caminhoTexto = System.getenv("DADOS_CAMINHO")?.takeIf { it.isNotBlank() } ?: "dados/tarefas.txt"
    val lista = ListaTarefas(Path.of(caminhoTexto))

    try {
        when (val comando = args.getOrNull(0)?.lowercase()) {
            null, "ajuda", "--help", "-h" -> ajuda()
            "adicionar" -> {
                exigir(args.size == 4, "Uso: adicionar \"<titulo>\" <prioridade> <minutos> (ex.: adicionar \"Estudar Kotlin\" ALTA 60)")
                val minutos = args[3].toIntOrNull() ?: throw IllegalArgumentException("Minutos inválidos: ${args[3]}")
                val tarefa = lista.adicionar(args[1], args[2], minutos)
                println("Adicionada: ${formatar(tarefa)}")
            }
            "listar" -> {
                exigir(args.size <= 2, "Uso: listar [PENDENTE|CONCLUIDA]")
                val tarefas = if (args.size == 2) lista.listarPorStatus(args[1]) else lista.listar()
                if (tarefas.isEmpty()) {
                    println("Nenhuma tarefa.")
                } else {
                    tarefas.forEach { println(formatar(it)) }
                }
            }
            "quadro" -> {
                exigir(args.size == 1, "Uso: quadro")
                lista.quadro().forEach { grupo ->
                    println("${grupo.status} (${grupo.total}):")
                    if (grupo.tarefas.isEmpty()) {
                        println("  (vazio)")
                    } else {
                        grupo.tarefas.forEach { println("  ${formatar(it)}") }
                    }
                }
            }
            "resumo" -> {
                val r = lista.resumir()
                println("Total: ${r.total}")
                println("Concluídas: ${r.concluidas}")
                println("Pendentes: ${r.pendentes}")
                println("Minutos pendentes: ${r.minutosPendentes}")
                println("Minutos concluídos: ${r.minutosConcluidos}")
            }
            "concluir" -> {
                val id = idDe(args)
                println("Concluída: ${formatar(lista.concluir(id))}")
            }
            "reabrir" -> {
                val id = idDe(args)
                println("Reaberta: ${formatar(lista.reabrir(id))}")
            }
            "remover" -> {
                val id = idDe(args)
                lista.remover(id)
                println("Removida a tarefa $id")
            }
            else -> {
                System.err.println("Comando desconhecido: $comando")
                ajuda()
                exitProcess(1)
            }
        }
    } catch (e: IllegalArgumentException) {
        System.err.println("Erro: ${e.message}")
        exitProcess(1)
    } catch (e: NumberFormatException) {
        System.err.println("Erro: número inválido (${e.message})")
        exitProcess(1)
    }
}

private fun formatar(tarefa: Tarefa): String =
    "#${tarefa.id} [${tarefa.status}] ${tarefa.titulo} (${tarefa.prioridade}, ${tarefa.estimativaMinutos} min)"

private fun exigir(condicao: Boolean, mensagem: String) {
    require(condicao) { mensagem }
}

private fun idDe(args: Array<String>): Long {
    exigir(args.size == 2, "Uso: ${args[0]} <id>")
    return args[1].toLongOrNull() ?: throw IllegalArgumentException("Id inválido: ${args[1]}")
}

private fun ajuda() {
    println(
        """
        Uso: tarefas-kotlin <comando> [argumentos]

        Comandos:
          adicionar "<titulo>" <BAIXA|MEDIA|ALTA> <minutos>
          listar [PENDENTE|CONCLUIDA]
          quadro
          resumo
          concluir <id>
          reabrir <id>
          remover <id>
          ajuda

        Dados: arquivo definido pela variável de ambiente DADOS_CAMINHO (padrão: dados/tarefas.txt)
        """.trimIndent()
    )
}
