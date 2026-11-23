# Troya — Frontend

Frontend institucional e comercial da Troya (locação de containers e equipamentos).
HTML, CSS e JavaScript puros, organizados como *natural templates* do Thymeleaf
para integração futura com Spring Boot.

## Estrutura

```
src/main/resources/
├── templates/                  → templates Thymeleaf (abrem também como HTML estático)
│   ├── index.html              → Início
│   ├── quem-somos.html         → Quem somos
│   ├── catalogo.html           → Catálogo
│   ├── cotacao.html            → Solicitar cotação
│   └── fragments/
│       ├── header.html         → <head> e cabeçalho (head(title,page), header(active))
│       └── footer.html         → rodapé e scripts (footer, scripts(page))
└── static/
    ├── css/
    │   ├── base.css            → tokens (cores, tipografia, espaçamento), reset, utilitários
    │   ├── components.css      → botões, header, footer, chips, campos, modal, CTA, toast
    │   └── pages/              → home.css, about.css, catalog.css, quote.css
    ├── js/
    │   ├── main.js             → header, menu, revelação ao rolar, parallax, modal, toast
    │   └── pages/              → home.js, about.js, catalog.js, quote.js
    └── img/
        ├── brand/              → logo: versão aço (principal), grafite e original
        ├── equipment/          → fotos dos equipamentos
        └── photos/             → fotos institucionais (otimizadas)
```

## Visualizar sem backend

```
python -m http.server 5510 --directory src/main/resources
```

Abrir `http://localhost:5510/templates/index.html`.

## Integração com Spring Boot

- Cada template tem os atributos estáticos (`href`, `src`) **e** os equivalentes `th:*`
  (`th:href="@{/catalogo}"`, `th:src="@{/img/...}"`). Rotas previstas:
  `/`, `/quem-somos`, `/catalogo`, `/cotacao`.
- Header/footer são substituídos pelos fragmentos via `th:replace`.
- **Catálogo**: o primeiro `<article class="equip">` contém `th:each="e : ${equipamentos}"`;
  os demais são protótipos com `th:remove="all"`. Campos esperados estão documentados
  em comentário no próprio template. Filtros, ficha técnica e comparação leem os dados do
  HTML renderizado — nenhuma alteração de JS é necessária.
- **Home**: vitrine e showroom usam `${destaques}`.
- **Cotação**: `th:action="@{/cotacao}"`, `th:object="${cotacao}"`, campos
  `nome, empresa, email, telefone, equipamento, quantidade, local, mensagem`.
  O formulário está com `data-mode="demo"` (envio simulado). Para enviar ao backend,
  trocar para `data-mode="server"`.
- `?equipamento=<slug>` pré-seleciona o equipamento na cotação;
  `?categoria=dry|refrigerado|especial` e `?tamanho=20|40` filtram o catálogo.

## Conteúdo

- Textos institucionais são provisórios e não contêm dados de história, números,
  clientes ou certificações.
- Especificações técnicas são valores de referência do padrão ISO, sinalizados como tal.
  Disponibilidade aparece como "Sob consulta" até ser informada pelo backend.
