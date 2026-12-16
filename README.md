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

## Comandos

| Comando | Descrição |
|---|---|
| `adicionar "<titulo>" <BAIXA\|MEDIA\|ALTA> <minutos>` | Cria tarefa pendente |
| `listar` | Lista todas as tarefas |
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

- `src/main/kotlin/br/com/m1000/tarefas/Tarefas.kt` — `Tarefa`, `ResumoTarefas`, regras (`ListaTarefas`) e persistência.
- `Main.kt` — CLI (`mainClass` gerada: `br.com.m1000.tarefas.MainKt`).
- `src/test/kotlin/.../TarefasTest.kt` — testes JUnit 5 das regras e da persistência temporária.
