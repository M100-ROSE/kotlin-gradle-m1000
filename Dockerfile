FROM gradle:8.10-jdk21 AS builder
WORKDIR /app
COPY . .
RUN gradle --no-daemon test installDist

FROM eclipse-temurin:21-jre-alpine
COPY --from=builder /app/build/install/tarefas-kotlin/ /opt/tarefas/
ENV DADOS_CAMINHO=/dados/tarefas.txt
VOLUME ["/dados"]
ENTRYPOINT ["/opt/tarefas/bin/tarefas-kotlin"]
CMD ["ajuda"]
