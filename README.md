# Troya — Container Leasing

Aplicação web da **Troya**, empresa de locação de containers. O site apresenta a empresa,
o catálogo de containers e recebe solicitações de cotação. Tudo é gravado em um banco
**PostgreSQL** e os containers são gerenciados por uma página de administração (CRUD).

- **Site público:** Início, Quem Somos, Catálogo e Solicitar Cotação.
- **Gestão:** `/admin/containers` (cadastrar, consultar, editar e excluir containers) e
  `/admin/cotacoes` (consulta das cotações recebidas).

**Publicado em:** https://troya-web.onrender.com
(área administrativa: link **"Administrativo"** no rodapé de qualquer página, ou
https://troya-web.onrender.com/admin/containers e https://troya-web.onrender.com/admin/cotacoes)

> Plano gratuito do Render: depois de 15 minutos sem acesso o serviço "dorme" e a primeira
> visita pode levar cerca de 1 minuto para carregar. Veja a [seção 12](#12-implantação-no-render-docker).

---

## 1. Tecnologias

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 17 |
| Framework | Spring Boot 4.1.2 (Spring Web MVC) |
| Build | Maven, pelo Maven Wrapper (`mvnw` / `mvnw.cmd`) |
| Páginas | Thymeleaf + HTML, CSS e JavaScript puros (sem frameworks de frontend) |
| Banco de dados | PostgreSQL + driver PostgreSQL |
| Acesso a dados | Spring Data JDBC (dependência) + **JdbcTemplate com SQL escrito à mão** |
| Implantação | Docker + Render |

> Não usamos JPA, Hibernate, `JpaRepository`, ORM nem banco em memória.
> Todo o SQL está nos DAOs e é executado pelo `JdbcTemplate`, sempre com parâmetros `?`.

---

## 2. Estrutura do projeto

```
Troya/
├── .mvn/wrapper/                       → configuração do Maven Wrapper
├── src/
│   ├── main/
│   │   ├── java/com/troya/
│   │   │   ├── TroyaApplication.java   → inicia a aplicação
│   │   │   ├── MenuController.java     → páginas públicas e envio da cotação
│   │   │   ├── AdminController.java    → CRUD de containers e consulta de cotações
│   │   │   └── model/
│   │   │       ├── Container.java  ContainerDAO.java  ContainerService.java
│   │   │       ├── Cliente.java    ClienteDAO.java    ClienteService.java
│   │   │       ├── Cotacao.java    CotacaoDAO.java    CotacaoService.java
│   │   │       └── CotacaoItem.java
│   │   └── resources/
│   │       ├── application.yaml        → porta e conexão (variáveis de ambiente)
│   │       ├── schema-postgres.sql     → tabelas, chaves e carga inicial do catálogo
│   │       ├── templates/              → páginas Thymeleaf
│   │       │   ├── index.html  quem-somos.html  catalogo.html  solicitar-cotacao.html
│   │       │   ├── error.html          → página de erro (404/500) com a identidade do site
│   │       │   ├── fragments/          → header.html e footer.html compartilhados
│   │       │   └── admin/              → containers.html, container-form.html, cotacoes.html
│   │       └── static/
│   │           ├── css/                → base.css, components.css, pages/*.css
│   │           ├── js/                 → main.js, pages/*.js
│   │           └── img/                → brand/ (logotipo), equipment/ (containers), photos/
│   └── test/java/com/troya/model/      → testes automatizados (JUnit + Mockito)
├── docs/                               → manual de identidade visual
├── Dockerfile
├── mvnw / mvnw.cmd
└── pom.xml
```

Organização igual à das aulas: o **Controller** recebe a requisição e chama o **Service**;
o **Service** aplica as regras de negócio e chama o **DAO**; o **DAO** executa o SQL;
o **Model** representa cada tabela. As imagens e o logotipo continuam em `static/img/`
(estrutura original do frontend aprovado).

---

## 3. Requisitos para executar localmente

- **Java 17** ou superior (`java -version`).
- **PostgreSQL** instalado e em execução (testado com PostgreSQL 18).
- Não é preciso instalar o Maven: o projeto usa o Maven Wrapper.

---

## 4. Banco de dados

### 4.1 Criar o banco

```sql
CREATE DATABASE troya;
```

Pelo terminal (PowerShell, ajustando o caminho da versão instalada):

```powershell
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -c "CREATE DATABASE troya;"
```

### 4.2 Tabelas

Não é preciso rodar nenhum script à mão. A cada inicialização, o Spring Boot executa o
`schema-postgres.sql` (`spring.sql.init.mode: always`). O script:

- usa `CREATE TABLE IF NOT EXISTS` e `CREATE INDEX IF NOT EXISTS`: **nunca apaga dados**;
- cadastra os **8 containers do catálogo original** (mesmos textos, especificações e imagens
  do site), **somente quando a tabela `container` está vazia** (primeira execução).

### 4.3 Estrutura e relacionamentos

```
CLIENTE (1) ──────< (N) COTACAO (1) ──────< (N) COTACAO_ITEM (N) >────── (1) CONTAINER
```

| Tabela | Campos | Regras |
|---|---|---|
| `cliente` | id, nome, empresa, email, telefone | `email` único: identifica o cliente |
| `container` | id, codigo, nome, categoria, rotulo, tamanho, descricao, dimensoes_externas, dimensoes_internas, capacidade, carga_maxima, tara, destaque, aplicacoes, imagem, status | `codigo` único; `categoria` ∈ {dry, refrigerado, especial}; `tamanho` ∈ {20, 40}; `status` ∈ {ATIVO, INATIVO} |
| `cotacao` | id, cliente_id, data, local_entrega, mensagem, status | `cliente_id` → `cliente.id` (**ON DELETE RESTRICT**) |
| `cotacao_item` | id, cotacao_id, container_id, quantidade | `cotacao_id` → `cotacao.id` (**ON DELETE CASCADE**); `container_id` → `container.id` (**ON DELETE RESTRICT**); `quantidade > 0`; um container por cotação (`UNIQUE`) |

- **Um cliente pode fazer várias cotações** (1:N): o e-mail é reaproveitado. Se a mesma pessoa
  pede outra cotação, os dados de contato são atualizados e o mesmo registro de cliente é usado.
- **Uma cotação pertence a um cliente** (`cliente_id NOT NULL`).
- **Cotação e container são N:N**, resolvido pela tabela `cotacao_item` com a quantidade.
- **Sem registros órfãos:** itens são apagados junto com a cotação (CASCADE); um container que
  aparece em cotações não pode ser apagado (RESTRICT), e nem um cliente que tem cotações.

O formulário do site não pede CPF, por isso a tabela `cliente` não tem esse campo.
Os campos seguem exatamente o formulário real.

---

## 5. Configuração (`application.yaml`) e variáveis de ambiente

A conexão com o PostgreSQL é declarada no `src/main/resources/application.yaml`, no padrão
das aulas. Os valores vêm de variáveis de ambiente (o valor depois de `:` é o padrão local):

```yaml
server:
  port: ${PORT:8080}

spring:
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/troya}
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD}
    driver-class-name: org.postgresql.Driver

  sql:
    init:
      mode: always
      schema-locations: classpath:schema-postgres.sql
```

O arquivo também define `encoding: UTF-8` para o script e a sessão só por cookie
(`server.servlet.session.tracking-modes: cookie`), usada pelas mensagens após o redirect.

As credenciais **não ficam no código**. O `application.yaml` lê:

| Variável | Exemplo | Padrão |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/troya` | `jdbc:postgresql://localhost:5432/troya` |
| `DB_USERNAME` | `postgres` | `postgres` |
| `DB_PASSWORD` | a senha do seu PostgreSQL | **obrigatória** (sem padrão) |
| `PORT` | `8080` | `8080` (o Render define automaticamente) |

No PowerShell (vale para a janela atual):

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/troya"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "sua_senha"
```

---

## 6. Como executar

Na pasta do projeto, com as variáveis definidas:

```powershell
.\mvnw.cmd spring-boot:run
```

Ou gerando o JAR e executando:

```powershell
.\mvnw.cmd package
```

```powershell
java -jar target\troya.jar
```

No Linux/macOS use `./mvnw` no lugar de `.\mvnw.cmd`.

### Endereços

| Página | URL |
|---|---|
| Início | http://localhost:8080/ |
| Quem somos | http://localhost:8080/quem-somos |
| Catálogo | http://localhost:8080/catalogo |
| Solicitar cotação | http://localhost:8080/solicitar-cotacao |
| **Gestão de containers (CRUD)** | http://localhost:8080/admin/containers |
| Cotações recebidas | http://localhost:8080/admin/cotacoes |

A área administrativa **não tem login** (a atividade não exige autenticação). Ela é acessada
pelo link discreto **"Administrativo"**, no rodapé de todas as páginas, ao lado de "Voltar ao topo".
As abas **Containers** e **Cotações** levam de uma área para a outra.

### Rotas

| Método | Rota | Finalidade |
|---|---|---|
| GET | `/` | Página inicial (vitrines com containers ativos do banco) |
| GET | `/quem-somos` | Página institucional |
| GET | `/catalogo` | Catálogo (containers ATIVOS do PostgreSQL) |
| GET | `/solicitar-cotacao?container={id}` | Formulário de cotação (o id já deixa o container selecionado) |
| POST | `/solicitar-cotacao` | Registra cliente, cotação e itens; redireciona para a confirmação |
| GET | `/admin/containers` | Lista todos os containers |
| GET | `/admin/containers/novo` | Formulário de cadastro |
| POST | `/admin/containers/salvar` | Cadastra (id = 0) ou atualiza (id > 0) |
| GET | `/admin/containers/editar/{id}` | Formulário de edição com os dados atuais |
| POST | `/admin/containers/status/{id}` | Inativa um container ativo ou reativa um inativo |
| POST | `/admin/containers/excluir/{id}` | Exclui (bloqueado se houver cotações) |
| GET | `/admin/cotacoes` | Consulta das cotações com cliente e itens |

Todas as operações POST terminam com **redirect** (padrão Post/Redirect/Get): atualizar a página
não reenvia o formulário.

---

## 7. Como testar o CRUD (demonstração)

Clique em **Administrativo** no rodapé do site (ou acesse **/admin/containers**).
Cada linha da lista tem as ações **Ver** (abre o card no catálogo publicado), **Editar**,
**Inativar/Ativar** e **Excluir**.

1. **READ (consultar):** a tabela mostra os containers lidos do PostgreSQL, com status e
   o número de cotações de cada um. Confira em `/catalogo` que os ativos aparecem no site.
2. **CREATE (cadastrar):** clique em **Novo container**.
   - Envie o formulário vazio: o `ContainerService` recusa e destaca os campos obrigatórios.
   - Preencha os campos, escolha uma imagem e clique em **Cadastrar container**.
   - A lista volta com a mensagem de sucesso e a linha nova destacada; o container aparece no catálogo.
   - Um código já existente (ex.: `20' DC`) é recusado.
3. **UPDATE (editar):** clique em **Editar** em uma linha. O formulário abre **com os dados atuais**.
   Altere o nome e salve: a lista volta com a linha atualizada destacada.
4. **INATIVAR / ATIVAR:** clique em **Inativar**. O container some do catálogo e do formulário de
   cotação (as cotações antigas continuam intactas). O botão vira **Ativar**, que o devolve ao site.
   O status também pode ser trocado no formulário de edição.
5. **DELETE (excluir):** clique em **Excluir** e confirme na janela.
   - Container **sem cotações**: é apagado do banco.
   - Container **que aparece em cotações**: a exclusão é **bloqueada** e uma mensagem explica
     o motivo, sugerindo inativá-lo. Para ver isso, faça antes uma cotação com ele.

Conferência direta no banco (opcional):

```sql
SELECT id, codigo, nome, status FROM container ORDER BY id;
```

---

## 8. Como testar o formulário de cotação

1. No catálogo, clique em **Solicitar cotação** em um card: o container já vem selecionado
   (`?container={id}`, o id real do banco).
2. Preencha os dados e envie. A página mostra **"Obrigado, {nome}."** com o resumo.
3. Em `/admin/cotacoes` aparece a cotação com o cliente e os itens. No banco:

```sql
SELECT ct.id, cl.nome, cl.email, co.codigo, i.quantidade, ct.local_entrega, ct.data
FROM cotacao ct
JOIN cliente cl ON cl.id = ct.cliente_id
LEFT JOIN cotacao_item i ON i.cotacao_id = ct.id
LEFT JOIN container co ON co.id = i.container_id
ORDER BY ct.id DESC;
```

4. Envie outra cotação com o **mesmo e-mail**: o cliente é o mesmo (1 cliente → N cotações).
5. A opção **"Preciso de orientação para escolher"** registra a cotação sem itens. A equipe
   comercial indica o container depois.

Se algo der errado (ex.: o container foi inativado enquanto o formulário estava aberto),
a página volta **com os dados preenchidos** e a mensagem no campo correspondente.

---

## 9. Regra de negócio

**Somente containers ATIVOS podem ser incluídos em uma solicitação de cotação.**

Implementada em `CotacaoService.validar()`, no servidor, e não apenas no HTML/JavaScript.
Para cada item enviado, o service verifica:

- se algum container foi selecionado;
- se o **container existe** no banco;
- se o container está **ATIVO**;
- se a **quantidade é maior que zero** (e no máximo 99, o limite do formulário);
- se não há container repetido na mesma cotação.

Também valida os dados do cliente (`ClienteService.validar()`) e o local de entrega.
Uma cotação inválida não é gravada.

A gravação (`CotacaoService.registrar()`) é **transacional** (`@Transactional`):
cliente → cotação → itens são gravados juntos. Se qualquer passo falhar, nada fica no banco.

---

## 10. Conceito de POO escolhido: **Sobrecarga (Overloading)**

### O que é

Sobrecarga é ter **vários métodos (ou construtores) com o mesmo nome na mesma classe,
mas com listas de parâmetros diferentes**. O Java decide qual executar **em tempo de
compilação**, olhando os argumentos da chamada.

### Por que é o mais adequado ao Troya

Analisamos os cinco conceitos com base nas entidades reais (Container, Cliente, Cotação, Item):

| Conceito | Avaliação no domínio do Troya |
|---|---|
| Herança | Os containers do catálogo (Dry, Reefer, Open Top, Tanque, Flat Rack) têm **exatamente os mesmos atributos**; criar subclasses seria artificial. |
| Abstração | Exigiria uma classe abstrata sem necessidade real: nenhuma entidade tem um "comportamento comum com implementações diferentes". |
| Polimorfismo de tipos | Também dependeria de uma hierarquia de classes que o sistema não tem. |
| Sobrescrita | Só apareceria de forma decorativa (ex.: `toString()`), sem papel no funcionamento. |
| **Sobrecarga** | **Surge naturalmente:** o sistema realmente precisa criar e consultar os mesmos objetos de formas diferentes. |

Exemplos reais:

- um **container** é criado **vazio** quando o formulário do admin é enviado (o Spring preenche
  pelos setters) e **completo** quando vem do banco;
- a **lista de containers** é pedida **completa** na gestão e **filtrada por status** no catálogo e na cotação.

### Onde está implementado

Procure pelo comentário **`POO — SOBRECARGA`** no código.

| Classe | Sobrecarga | Quem usa |
|---|---|---|
| `Container` | `Container()` e `Container(id, codigo, nome, ... status)` | Construtor vazio: `AdminController` (novo cadastro) e o Spring ao receber o formulário (`th:object`). Construtor completo: `Container.converter()`, ao ler um registro do banco. |
| `ContainerDAO` | `listar()` e `listar(String status)` | Dois SQL diferentes: `SELECT * FROM container` e `... WHERE status = ?`. |
| `ContainerService` | `listar()` e `listar(String status)` | `AdminController` usa `listar()`; `MenuController` usa `listar(Container.ATIVO)` no catálogo e na cotação. |

### Como funciona na prática

```java
// AdminController — gestão: todos os containers
containerService.listar();

// MenuController — catálogo: somente os ativos
containerService.listar(Container.ATIVO);

// Mesmo nome, parâmetros diferentes → o compilador escolhe o método certo.
```

```java
new Container();                          // formulário vazio
new Container(1, "20' DC", "Container Dry 20'", ..., "ATIVO");   // registro do banco
```

### Como explicar ao professor

> "No Troya usamos **sobrecarga**. A classe `Container` tem dois construtores: um vazio,
> que o Spring usa para receber o formulário de cadastro, e um completo, que o DAO usa para
> montar o objeto com os dados do banco. No `ContainerService` e no `ContainerDAO`, o método
> `listar()` existe em duas versões: sem parâmetro, que traz todos os containers para a tela
> de gestão, e `listar(String status)`, que traz só os ativos para o catálogo. O nome é o
> mesmo, a assinatura muda, e o Java escolhe a versão pelos argumentos. Escolhemos esse
> conceito porque os containers não têm diferenças de comportamento que justifiquem herança
> ou polimorfismo; a sobrecarga resolve uma necessidade real do sistema."

O teste `ContainerServiceTest.sobrecargaDeListar()` demonstra as duas versões de `listar`.

---

## 11. Testes

### Testes automatizados (não precisam de banco)

```powershell
.\mvnw.cmd test
```

São 17 testes (JUnit 5 + Mockito) nos services:

- `CotacaoServiceTest`: aceita container ativo; recusa container inativo, inexistente ou não
  selecionado; recusa quantidade 0 ou negativa; recusa e-mail e telefone inválidos; não grava
  nada quando a cotação é inválida; grava cliente, cotação e item; reaproveita o cliente pelo
  e-mail; opção "orientação" sem itens.
- `ContainerServiceTest`: bloqueia a exclusão de container com cotações; exclui quando não há;
  informa registro inexistente; valida campos obrigatórios; lista as imagens do projeto;
  sobrecarga de `listar`.

### Testes executados no desenvolvimento

Também foram feitos testes de ponta a ponta no navegador (Playwright + Microsoft Edge),
com a aplicação real ligada a um PostgreSQL. Eles verificaram: navegação e carregamento de
CSS, JS, imagens e logotipo; catálogo e home vindos do banco; CRUD completo; bloqueio de
exclusão; regras de negócio no servidor; envio de cotação com persistência; e *rollback*
da transação com uma falha simulada. Também compararam as capturas de tela com o frontend
aprovado: o visual ficou idêntico.

### Testes em produção (Render)

Após o deploy, os mesmos fluxos foram testados pela URL pública, sem acesso direto ao banco:
as quatro páginas com CSS, JS, imagens e logotipo; menu e links do rodapé; o catálogo com os
8 containers vindos do PostgreSQL; o CRUD completo com um registro de teste (criado, editado,
inativado e excluído); a recusa de container inativo, inexistente e de quantidade 0 ou
negativa; o envio de uma cotação com cliente, cotação e item persistidos; o bloqueio da
exclusão de um container com cotação; e a permanência dos dados após um novo deploy.

---

## 12. Implantação no Render (Docker)

O `Dockerfile` compila o projeto com Java 17 e o Maven Wrapper (`./mvnw -B package`, que também
roda os testes), gera `target/troya.jar` e executa `java -jar troya.jar`.

### Implantação atual

| Item | Configuração |
|---|---|
| URL pública | https://troya-web.onrender.com |
| Web Service | `troya-web` — Docker, branch `main`, deploy automático a cada commit, health check `/` |
| Banco | `troya-db` — PostgreSQL 18, banco `troya`, usuário `troya` |
| Região | Oregon (US West), a mesma para os dois serviços (rede privada) |
| Plano | **Free** nos dois serviços ($0/mês) |

**Limitações do plano gratuito:**

- O Web Service "dorme" após 15 minutos sem acesso; a próxima visita espera cerca de 1 minuto
  (a inicialização do Spring Boot com 0,1 CPU leva por volta de 60 segundos). Há 750 horas grátis por mês.
- O PostgreSQL gratuito tem 1 GB, não tem backup e **expira 30 dias após a criação**
  (o atual expira em **27/12/2026**). Depois disso há 14 dias para migrar para um plano pago;
  sem isso, o banco e os dados são apagados.

### 12.1 Banco PostgreSQL no Render

1. No painel do Render: **New → Postgres**. Nome `troya-db`, *Database* `troya`, *User* `troya`,
   mesma região do serviço web e plano **Free**.
2. Na página do banco, em **Connections**, use os dados da conexão **interna**: **Hostname**,
   **Port**, **Database**, **Username** e **Password**.

### 12.2 Serviço web

1. **New → Web Service** → conecte o repositório do GitHub.
2. **Language/Runtime:** `Docker` (o Render encontra o `Dockerfile` na raiz). Plano **Free**,
   mesma região do banco. Em *Advanced*, *Health Check Path* = `/`.
3. Em **Environment Variables**, cadastre:

| Variável | Valor |
|---|---|
| `DB_URL` | `jdbc:postgresql://<Hostname>:<Port>/<Database>` |
| `DB_USERNAME` | o *Username* do banco |
| `DB_PASSWORD` | o *Password* do banco |

> Atenção: o Render mostra a URL no formato `postgresql://usuario:senha@host/banco`.
> O Java precisa do formato **JDBC**: `jdbc:postgresql://host:5432/banco`, com o usuário
> e a senha em variáveis separadas.

4. Crie o serviço. A porta é lida da variável `PORT`, que o Render define automaticamente.
   Na primeira inicialização, as tabelas e o catálogo inicial são criados sozinhos.

Nenhuma credencial fica no `Dockerfile`, no `application.yaml` ou no GitHub.

---

## 13. Frontend

- As páginas são *natural templates*: cada uma tem os atributos estáticos (`href`, `src`) e os
  equivalentes `th:*`. Elas abrem também como HTML estático, para revisão visual sem o backend:

  ```powershell
  python -m http.server 5510 --directory src/main/resources
  ```

  Depois, abra `http://localhost:5510/templates/index.html`. Nesse modo os dados são os
  protótipos estáticos e o formulário não envia.
- O catálogo, a vitrine da home, o showroom e o seletor da cotação são preenchidos com
  `th:each` a partir do banco. Filtros, ficha técnica e comparação continuam no JavaScript
  original, que lê os cards renderizados.
- `?categoria=dry|refrigerado|especial` e `?tamanho=20|40` filtram o catálogo;
  `#eq-<código>` (ex.: `#eq-40hc`) destaca um card.
- As especificações técnicas são valores de referência do padrão ISO, sinalizados como tal no site.
