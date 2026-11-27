-- =========================================================================
-- TROYA — schema-postgres.sql
-- Executado pelo Spring Boot a cada inicialização (spring.sql.init).
-- Todos os comandos são seguros para reexecução: nenhuma tabela é apagada
-- e nenhum dado existente é sobrescrito.
-- =========================================================================

-- -------------------------------------------------------------------------
-- CLIENTE: quem solicita cotações (campos do formulário de cotação).
-- O e-mail identifica o cliente: um mesmo cliente pode fazer várias cotações.
-- -------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cliente (
    id        SERIAL       PRIMARY KEY,
    nome      VARCHAR(120) NOT NULL,
    empresa   VARCHAR(120) NOT NULL,
    email     VARCHAR(160) NOT NULL UNIQUE,
    telefone  VARCHAR(20)  NOT NULL
);

-- -------------------------------------------------------------------------
-- CONTAINER: modelos apresentados no catálogo.
-- status ATIVO = disponível para cotação e visível no catálogo.
-- -------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS container (
    id                  SERIAL       PRIMARY KEY,
    codigo              VARCHAR(12)  NOT NULL UNIQUE,
    nome                VARCHAR(80)  NOT NULL,
    categoria           VARCHAR(20)  NOT NULL CHECK (categoria IN ('dry', 'refrigerado', 'especial')),
    rotulo              VARCHAR(60)  NOT NULL,
    tamanho             INTEGER      NOT NULL CHECK (tamanho IN (20, 40)),
    descricao           VARCHAR(500) NOT NULL,
    dimensoes_externas  VARCHAR(60)  NOT NULL,
    dimensoes_internas  VARCHAR(60)  NOT NULL,
    capacidade          VARCHAR(60)  NOT NULL,
    carga_maxima        VARCHAR(60)  NOT NULL,
    tara                VARCHAR(60)  NOT NULL,
    destaque            VARCHAR(120) NOT NULL,
    aplicacoes          VARCHAR(500) NOT NULL DEFAULT '',
    imagem              VARCHAR(200) NOT NULL,
    status              VARCHAR(10)  NOT NULL DEFAULT 'ATIVO' CHECK (status IN ('ATIVO', 'INATIVO'))
);

-- -------------------------------------------------------------------------
-- COTACAO: solicitação feita por um cliente (N cotações para 1 cliente).
-- ON DELETE RESTRICT impede apagar um cliente que possui cotações.
-- -------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cotacao (
    id             SERIAL        PRIMARY KEY,
    cliente_id     INTEGER       NOT NULL REFERENCES cliente (id) ON DELETE RESTRICT,
    data           TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    local_entrega  VARCHAR(200)  NOT NULL,
    mensagem       VARCHAR(1000),
    status         VARCHAR(20)   NOT NULL DEFAULT 'RECEBIDA'
);

-- -------------------------------------------------------------------------
-- COTACAO_ITEM: containers (e quantidades) de cada cotação.
-- Resolve o relacionamento N:N entre COTACAO e CONTAINER.
-- - Itens são apagados junto com a cotação (CASCADE): não ficam órfãos.
-- - Um container ligado a alguma cotação não pode ser apagado (RESTRICT).
-- -------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cotacao_item (
    id            SERIAL   PRIMARY KEY,
    cotacao_id    INTEGER  NOT NULL REFERENCES cotacao (id) ON DELETE CASCADE,
    container_id  INTEGER  NOT NULL REFERENCES container (id) ON DELETE RESTRICT,
    quantidade    INTEGER  NOT NULL CHECK (quantidade > 0),
    UNIQUE (cotacao_id, container_id)
);

CREATE INDEX IF NOT EXISTS idx_cotacao_cliente ON cotacao (cliente_id);
CREATE INDEX IF NOT EXISTS idx_cotacao_item_container ON cotacao_item (container_id);

-- -------------------------------------------------------------------------
-- Carga inicial do catálogo: os 8 containers que já existiam no site,
-- com os mesmos textos, especificações e imagens do projeto.
-- Só é executada quando a tabela está vazia (primeira inicialização).
-- -------------------------------------------------------------------------
INSERT INTO container (codigo, nome, categoria, rotulo, tamanho, descricao,
                       dimensoes_externas, dimensoes_internas, capacidade, carga_maxima, tara,
                       destaque, aplicacoes, imagem, status)
SELECT v.* FROM (VALUES
    ('20'' DC', 'Container Dry 20''', 'dry', 'Dry', 20,
     'Container padrão de 20 pés, versátil para armazenamento, apoio à construção civil e uso operacional.',
     '6,06 × 2,44 × 2,59 m', '5,90 × 2,35 × 2,39 m', '33,2 m³', '28.200 kg', '2.200 kg',
     'Uso geral e armazenamento',
     E'Armazenamento de materiais\nApoio à construção civil\nAlmoxarifado temporário',
     '/img/equipment/20dc.jpg', 'ATIVO'),
    ('40'' DC', 'Container Dry 40''', 'dry', 'Dry', 40,
     'Container padrão de 40 pés, com o dobro do comprimento do modelo de 20, para volumes maiores.',
     '12,19 × 2,44 × 2,59 m', '12,03 × 2,35 × 2,39 m', '67,7 m³', '26.700 kg', '3.750 kg',
     'Maior volume em formato padrão',
     E'Armazenagem de grande volume\nOperações logísticas\nEstoque temporário',
     '/img/equipment/40dc.jpg', 'ATIVO'),
    ('40'' HC', 'Container High Cube 40''', 'dry', 'Dry · High Cube', 40,
     'Versão com maior altura interna do container de 40 pés, indicada para volumes maiores e cargas de maior altura.',
     '12,19 × 2,44 × 2,90 m', '12,03 × 2,35 × 2,69 m', '76,3 m³', '26.500 kg', '3.900 kg',
     'Altura interna ampliada',
     E'Cargas volumosas\nItens de maior altura\nOperações logísticas',
     '/img/equipment/40hc.jpg', 'ATIVO'),
    ('20'' RF', 'Container Reefer 20''', 'refrigerado', 'Refrigerado', 20,
     'Container refrigerado com unidade de controle de temperatura, para operações que exigem ambiente climatizado.',
     '6,06 × 2,44 × 2,59 m', '5,44 × 2,29 × 2,27 m', '28,3 m³', '27.400 kg', '3.000 kg',
     'Controle de temperatura (faixa típica de −30 °C a +30 °C)',
     E'Produtos perecíveis\nArmazenagem refrigerada\nOperações com controle térmico',
     '/img/equipment/20rf.jpg', 'ATIVO'),
    ('40'' RH', 'Container Reefer High Cube 40''', 'refrigerado', 'Refrigerado · High Cube', 40,
     'Container refrigerado de 40 pés com altura ampliada, para volumes maiores em ambiente com temperatura controlada.',
     '12,19 × 2,44 × 2,90 m', '11,58 × 2,29 × 2,50 m', '67,3 m³', '29.000 kg', '4.600 kg',
     'Controle de temperatura e altura ampliada',
     E'Grandes volumes refrigerados\nArmazenagem com controle térmico\nOperações logísticas refrigeradas',
     '/img/equipment/40rh.jpg', 'ATIVO'),
    ('20'' OT', 'Container Open Top 20''', 'especial', 'Especial · Open Top', 20,
     'Container com teto aberto e cobertura em lona, para cargas carregadas por cima ou com altura acima do padrão.',
     '6,06 × 2,44 × 2,59 m', '5,89 × 2,35 × 2,35 m', '32,5 m³', '28.100 kg', '2.300 kg',
     'Teto aberto com lona removível',
     E'Carregamento por içamento\nCargas com altura acima do padrão\nMáquinas e materiais a granel',
     '/img/equipment/20ot.jpg', 'ATIVO'),
    ('20'' TK', 'Container Tanque ISO 20''', 'especial', 'Especial · Tanque', 20,
     'Tanque cilíndrico em estrutura ISO para armazenamento e movimentação de líquidos a granel.',
     '6,06 × 2,44 × 2,59 m', 'Tanque cilíndrico', '21.000 – 26.000 L', 'Sob consulta', '3.700 kg',
     'Armazenagem e movimentação de líquidos',
     E'Armazenagem de líquidos\nMovimentação a granel\nOperações industriais',
     '/img/equipment/20tk.jpg', 'ATIVO'),
    ('40'' FR', 'Flat Rack 40''', 'especial', 'Especial · Flat Rack', 40,
     'Plataforma com cabeceiras, indicada para cargas de grandes dimensões ou fora de padrão.',
     '12,19 × 2,44 × 2,59 m', '12,06 × 2,40 × 1,95 m', 'Plataforma aberta', '40.000 kg', '5.000 kg',
     'Cabeceiras para cargas fora de padrão',
     E'Máquinas de grande porte\nCargas de grandes dimensões\nEstruturas e peças especiais',
     '/img/equipment/40fr.jpg', 'ATIVO')
) AS v (codigo, nome, categoria, rotulo, tamanho, descricao,
        dimensoes_externas, dimensoes_internas, capacidade, carga_maxima, tara,
        destaque, aplicacoes, imagem, status)
WHERE NOT EXISTS (SELECT 1 FROM container);
