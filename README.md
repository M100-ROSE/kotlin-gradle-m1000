# Tarefas CLI — Kotlin + Gradle

CLI de tarefas em Kotlin (JVM 21) com Gradle, sem dependências de runtime além da stdlib do Kotlin. Os testes JUnit 5 rodam **durante o build** da imagem Docker.

> **Sem Gradle Wrapper:** este projeto não inclui `gradlew` nem o jar do wrapper. O build usa a imagem oficial `gradle:8.10-jdk21` (no Docker) ou um Gradle instalado localmente. O nome `tarefas-kotlin` vem de `rootProject.name` em `settings.gradle.kts` e define a pasta gerada pelo `installDist` (`build/install/tarefas-kotlin/`).

## Como rodar

### Com Docker (recomendado)

```bash
docker build -t tarefas-kotlin .
docker run --rm -v dados-kotlin:/dados tarefas-kotlin ajuda
docker run --rm -v dados-kotlin:/dados tarefas-kotlin adicionar "Estudar Kotlin" ALTA 60
docker run --rm -v dados-kotlin:/dados tarefas-kotlin listar
```

### Com Docker Compose

```bash
docker compose run --rm kotlin-gradle-m1000 adicionar "Estudar Kotlin" ALTA 60
docker compose run --rm kotlin-gradle-m1000 listar
```

### Local (requer JDK 21 + Gradle 8.x)

```bash
gradle test
gradle installDist
./build/install/tarefas-kotlin/bin/tarefas-kotlin ajuda
```

## Novidades

- **Quadro agrupado por status**: novo comando `quadro` imprime as seções por status, com título, contagem e tarefas (id, título, prioridade e estimativa), incluindo grupos vazios.
- **Filtro na listagem**: `listar PENDENTE` ou `listar CONCLUIDA` (o status é case-insensitive). Status inválido retorna erro em pt-BR no stderr e exit code `1`, mesmo com a lista vazia. `listar` sem argumento continua listando tudo, na ordem de cadastro (o filtro não reordena).
- Funções puras testáveis em `Tarefas.kt`: `agruparPorStatus(tarefas)`, `filtrarPorStatus(tarefas, status)`, `Status.normalizar(status)`, `ListaTarefas.listarPorStatus(status)` e `ListaTarefas.quadro()`. A persistência não mudou.

Exemplos:

```bash
docker run --rm -v dados-kotlin:/dados tarefas-kotlin listar PENDENTE
docker run --rm -v dados-kotlin:/dados tarefas-kotlin quadro
# equivalente local, após gradle installDist:
# ./build/install/tarefas-kotlin/bin/tarefas-kotlin quadro
```

Saída do `quadro` (grupos sempre exibidos, mesmo vazios):

```
PENDENTE (1):
  #1 [PENDENTE] Estudar Kotlin (ALTA, 60 min)
CONCLUIDA (0):
  (vazio)
```

Ordem de ordenação dentro de cada grupo do quadro (o projeto não tem campo de prazo): prioridade `ALTA` > `MEDIA` > `BAIXA` (prioridade desconhecida por último), depois `criadaEm` crescente (mais antigas primeiro), depois `id` crescente. Os grupos seguem a ordem canônica `PENDENTE`, `CONCLUIDA`; status fora do canônico encontrado em arquivo antigo/editado manualmente aparece em grupo extra ao final, em ordem alfabética, sem descartar a tarefa.

## Comandos

| Comando | Descrição |
|---|---|
| `adicionar "<titulo>" <BAIXA\|MEDIA\|ALTA> <minutos>` | Cria tarefa pendente |
| `listar [PENDENTE\|CONCLUIDA]` | Lista todas as tarefas ou só as do status informado |
| `quadro` | Quadro agrupado por status, com contagem e grupos vazios |
| `resumo` | Totais, concluídas/pendentes e minutos |
| `concluir <id>` | Marca como concluída (grava `concluidaEm`) |
| `reabrir <id>` | Volta para pendente |
| `remover <id>` | Apaga a tarefa |
| `ajuda` | Mostra a ajuda |

## Variáveis de ambiente

| Variável | Padrão | Descrição |
|---|---|---|
| `DADOS_CAMINHO` | `dados/tarefas.txt` (local) / `/dados/tarefas.txt` (Docker) | Arquivo de persistência |

## Persistência

Arquivo texto, uma linha por tarefa, com escape de `\` e `|`:

```
id|titulo|prioridade|status|estimativaMinutos|criadaEm|concluidaEm
```

## Estrutura

- `src/main/kotlin/br/com/m1000/tarefas/Tarefas.kt` — `Tarefa`, `ResumoTarefas`, `GrupoStatus`, regras (`ListaTarefas`, `agruparPorStatus`, `filtrarPorStatus`) e persistência.
- `Main.kt` — CLI (`mainClass` gerada: `br.com.m1000.tarefas.MainKt`).
- `src/test/kotlin/.../TarefasTest.kt` — testes JUnit 5 das regras e da persistência temporária.
