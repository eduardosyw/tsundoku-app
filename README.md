# Tsundoku

Estante virtual e lista de desejos para uso pessoal, feita para substituir uma lista de livros mantida no WhatsApp.

*Tsundoku* (積ん読) é a palavra japonesa para o hábito de comprar livros e deixá-los empilhados à espera de leitura.

![Aba "Quero ler" com livros em português e em inglês, uma série e dois livros na fila](docs/estante.png)

## O que faz

- **Estante** separada por idioma, com abas por status: quero ler, lendo, lido e abandonado. O site abre na lista de desejos.
- **Busca e filtros combinados** por texto, idioma, gênero e status, enquanto você digita e sem se importar com acentos.
- **Cadastro com busca:** encontra o livro por título ou ISBN e preenche o formulário, que continua editável.
- **Capa automática:** um livro com ISBN e sem capa recebe a imagem ao ser salvo.
- **Importação do WhatsApp:** lê a lista colada, sugere edição e capa para cada livro e mostra uma prévia antes de salvar.
- **Séries:** cadastro de vários volumes de uma vez, agrupados na estante com as capas em cascata ou com uma capa própria, e indicação do próximo volume a ler.
- **Lançamentos:** um livro em português ainda não lançado no Brasil mostra a previsão na estante.
- **Fila de leitura** opcional, para quando você quer definir os próximos livros.
- **Sorteio da próxima leitura** entre os livros que estão na tela, respeitando a ordem das séries.
- **Histórico de leitura** com o total de livros por ano; data exata e nota são opcionais.
- **Link para a Amazon Brasil** em cada livro, pelo ISBN ou por título e autor.
- **Backup com um clique:** baixa um arquivo JSON com todos os livros e séries.
- **Login** de usuário único, lembrado por 1 ano.

## Tecnologias

| Camada | Escolha |
|---|---|
| Back-end | Java 21, Spring Boot 4 (Web MVC, Data JPA, Security, Validation) |
| Banco | PostgreSQL, com migrations em Flyway |
| Front-end | Thymeleaf, HTMX e Tailwind CSS via CDN, sem Node.js |
| Testes | JUnit 5, Mockito, MockMvc e MockRestServiceServer |

## Como o código está organizado

```text
src/main/java/com/tsundoku
├── controller   rotas, formulários e fragmentos de HTML para o HTMX
├── service      regras de negócio
├── repository   consultas ao banco
├── model        entidades e enums
├── dto          dados de formulários e de telas
├── client       fontes externas: Google Books e Open Library
└── config       segurança e clientes HTTP

scripts          atalho do Windows para usar o site sem terminal
```

## Decisões de projeto

- **HTML pelo servidor em vez de SPA.** O HTMX troca só o trecho da página que mudou. O resultado é fluido, com um projeto só e sem etapa de build no front-end.
- **Fontes de busca atrás de interfaces.** Os serviços dependem de `BookSearchClient` e `IsbnSearchClient`, não do Google. A Open Library entrou como segunda fonte sem mudar nenhum controller.
- **Fonte externa nunca impede o cadastro.** As chamadas têm tempo limite, e uma falha apenas deixa o livro sem capa.
- **O Flyway é dono do banco.** O Hibernate só valida se as entidades batem com as tabelas.
- **CSRF também no HTMX.** O token vai no cabeçalho de cada ação. Se a sessão expira com a página aberta, o site volta para a tela de login em vez de exibi-la dentro da estante.
- **Paleta em um arquivo só.** Cores e fontes ficam em [theme.css](src/main/resources/static/css/theme.css), como variáveis CSS.

## Como rodar

Você precisa do Java 21 e do PostgreSQL instalados.

1. Crie o banco:

   ```sql
   CREATE DATABASE tsundoku;
   ```

2. Em `src/main/resources`, copie `application-local.properties.example` para `application-local.properties` e preencha a senha do banco e o login do site. Esse arquivo está no `.gitignore`.

3. Inicie e abra <http://localhost:8080>:

   ```bash
   ./mvnw spring-boot:run
   ```

   No PowerShell, use `.\mvnw spring-boot:run`.

### Atalho no Windows

Para usar o site no dia a dia sem abrir o terminal, crie um atalho na área de trabalho:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\instalar.ps1
```

O atalho inicia o site em segundo plano, se ele ainda não estiver no ar, e abre o navegador. Rode o mesmo comando de novo para atualizar a versão instalada, e `scripts\parar.ps1` para encerrar o site.

### Configurações opcionais

A chave da Google Books API é opcional. Sem ela, o Google pode recusar buscas por limite de uso. A Open Library não exige chave.

Para o login continuar valendo depois que o site reinicia, defina também `tsundoku.remember-me.key`.

## Testes

```bash
./mvnw test
```

Os testes não precisam de banco nem de internet.

## Uso de IA

O projeto foi desenvolvido com o Claude Code como acelerador, em etapas pequenas e com as decisões de arquitetura revisadas a cada uma.
