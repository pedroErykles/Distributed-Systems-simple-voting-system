# Sistema Distribuído de Votação

## Tecnologias utilizadas

- Java 17
- Maven
- Java Sockets TCP
- UDP Multicast
- Protocol Buffers (Protobuf)

## Requisitos

Antes de executar, tenha instalado:

- Java 17 ou superior
- Maven 3.8 ou superior

Para verificar:

```bash
java -version
mvn -version
```

## Como compilar

Na raiz do projeto, execute:

```bash
mvn clean compile
```

## Como executar o servidor

```bash
mvn exec:java -Dexec.mainClass=com.votacao.app.ServerMain
```

### Execução com parâmetros opcionais

```bash
mvn exec:java -Dexec.mainClass=com.votacao.app.ServerMain -Dexec.args="5000 5 data/server-state.bin"
```

Parâmetros:
- `5000` → porta TCP do servidor
- `5` → duração da votação em minutos
- `data/server-state.bin` → arquivo de persistência do estado

## Como executar o cliente administrador

```bash
mvn exec:java -Dexec.mainClass=com.votacao.app.AdminMain
```

## Como executar o cliente eleitor

```bash
mvn exec:java -Dexec.mainClass=com.votacao.app.EleitorMain
```

## Credenciais padrão

### Administrador
- usuário: `admin1`
- senha: `admin`

### Eleitores
- usuário: `eleitor1`
- senha: `123`

- usuário: `eleitor2`
- senha: `123`