<div align="center">

**Português** | [English](README.en.md)

#  Inventory Management

### Gestão de estoque, produtos e fornecedores para o seu negócio

![Java](https://img.shields.io/badge/Java_17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_4.1-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Hibernate](https://img.shields.io/badge/Hibernate-59666C?style=flat-square&logo=hibernate&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=flat-square&logo=postgresql&logoColor=white)
![Status](https://img.shields.io/badge/status-em%20desenvolvimento-yellow?style=flat-square)

</div>

---

##  Sobre o projeto

O **Inventory Management** é a API de um sistema ERP no modelo **SaaS**, para pequenas e médias empresas (lojas e indústrias) que precisam controlar estoque, compras, vendas, produção e emissão de notas fiscais. Cada empresa cadastrada só acessa os próprios dados. Este repositório contém o backend; o frontend é uma aplicação separada.

##  Funcionalidades

- **Produtos e estoque:** variações com SKU e código de barras, vários locais, transferências, inventário, lotes e validade (FEFO)
- **Compras:** pedidos de compra e importação do XML da NF-e, com assinatura digital conferida
- **Vendas:** baixa de estoque, vários pagamentos por venda, custo médio e margem
- **Maquininhas de cartão:** Mercado Pago Point, Stone e Cielo Smart, com taxas e recebíveis
- **Notas fiscais:** NF-e e NFC-e pela Focus NFe, com cancelamento, carta de correção, inutilização e contingência
- **Produção:** ficha técnica e ordens de produção
- **Clientes e fornecedores:** CPF/CNPJ validado e anonimização de clientes (LGPD)
- **Relatórios:** vendas, curva ABC, giro e posição do estoque, com exportação CSV
- **Painel de pendências:** o que exige ação, com resumo diário por e-mail
- **Acesso:** login em duas etapas, sessões com refresh token, perfis de administrador e usuário

##  Decisões técnicas

- **Isolamento por empresa:** as entidades de negócio estendem `TenantEntity` e o Hibernate filtra as consultas pela empresa do token.
- **Entidade associativa `ProductSupplier`:** modela a relação muitos-para-muitos entre produtos e fornecedores com atributos próprios (preço negociado, prazo de entrega, código no fornecedor). Por enquanto a API só mostra esses vínculos na consulta do fornecedor; não há rota para criá-los.
- **DTOs dedicados:** as rotas recebem e devolvem DTOs, evitando problemas de serialização do Hibernate (proxies, lazy loading) e desacoplando o modelo de domínio da API.
- **Mapeamento dentro dos serviços transacionais:** a conversão entre entidade e DTO acontece dentro da transação, com as relações *lazy* ainda acessíveis.
- **Schema controlado pelo Flyway:** o Hibernate apenas valida as tabelas (`ddl-auto=validate`).

## Tecnologias

- **Java 17** + **Spring Boot 4.1** (Web MVC, Validation, Security com OAuth2 Resource Server, Mail, Actuator)
- **Spring Data JPA / Hibernate**
- **PostgreSQL** + **Flyway** (migrations)
- **ShedLock** (tarefas agendadas em uma instância por vez)
- **springdoc-openapi** (OpenAPI 3 e Swagger UI)
- **Micrometer** com exportação opcional para o Datadog
- **Lombok** e **Jackson**
- **JUnit** com **H2** em memória nos testes
- **Docker**, **Caddy** e **GitHub Actions**

##  Estrutura do projeto

```text
src/main/java/.../modules/   um pacote por módulo (auth, product, stock, sale, fiscal, ...)
  globalClass/               base comum: entidades, criptografia, ICP-Brasil, limites, erros
src/main/resources/
  db/migration/              migrations do Flyway
  icp-brasil/                raízes e ACs da ICP-Brasil
src/test/                    testes automatizados
deploy/homolog/              ambiente de homologação com Docker Compose
```

##  Como executar

Requisitos: JDK 17 ou mais novo, PostgreSQL (a homologação usa o 16), OpenSSL e um servidor SMTP com autenticação e STARTTLS. O Maven é baixado pelo wrapper. Os comandos são para bash (no Windows, use o Git Bash).

```bash
# Clonar o repositório
git clone https://github.com/Coelho-Techne/inventory_manegement_ctp.git
cd inventory_manegement_ctp

# Criar o banco no PostgreSQL (as tabelas são criadas pelo Flyway)
createdb -U postgres inventory_management_ctp
export DB_PASSWORD=sua_senha

# Par de chaves RSA do JWT (privada assina, pública verifica), fora do repositório. Gere uma única vez
mkdir -p ~/.erp
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out ~/.erp/jwt-private.pem
openssl pkey -in ~/.erp/jwt-private.pem -pubout -out ~/.erp/jwt-public.pem
export JWT_PRIVATE_KEY_LOCATION=file:/caminho/.erp/jwt-private.pem   # caminho absoluto (Windows: file:C:/Users/voce/.erp/...)
export JWT_PUBLIC_KEY_LOCATION=file:/caminho/.erp/jwt-public.pem

# Chaves AES-256 e HMAC dos dados pessoais, diferentes entre si. Gere cada uma UMA vez com
# "openssl rand -base64 32", guarde em cofre e reutilize: com outra chave, os dados já gravados ficam ilegíveis
export DATA_ENCRYPTION_KEY=...
export BLIND_INDEX_KEY=...

# E-mail: o cadastro só é ativado pelo link enviado por e-mail
export SPRING_MAIL_HOST=smtp.exemplo.com SPRING_MAIL_USERNAME=... SPRING_MAIL_PASSWORD=... ALERTS_FROM=nao-responda@exemplo.com

# Só em desenvolvimento por http
export SESSION_COOKIE_SECURE=false

bash ./mvnw spring-boot:run
```

A API sobe em `http://localhost:8080`; confira com `curl http://localhost:8080/actuator/health`. Sem `SPRING_MAIL_HOST` a aplicação sobe, mas o link de confirmação não é enviado (nem aparece no log) e nenhuma empresa nova consegue entrar.

### Testes

```bash
bash ./mvnw verify
```

Os testes usam H2 em memória e chaves próprias de teste: não precisam de PostgreSQL nem de variáveis de ambiente.

### Variáveis de ambiente

As principais; as demais estão comentadas em `src/main/resources/application.properties`.

| Variável | Padrão | Uso |
|---|---|---|
| `DB_PASSWORD` | obrigatória | Senha do banco |
| `DB_URL` | `jdbc:postgresql://localhost:5432/inventory_management_ctp` | Endereço do banco |
| `DB_USERNAME` | `postgres` | Usuário do banco |
| `JWT_PRIVATE_KEY_LOCATION`, `JWT_PUBLIC_KEY_LOCATION` | obrigatórias | Chaves RSA do token (PEM) |
| `DATA_ENCRYPTION_KEY`, `BLIND_INDEX_KEY` | obrigatórias | Criptografia e índice de busca dos dados pessoais |
| `PUBLIC_BASE_URL` | `http://localhost:8080` | Endereço público da API, usado nos links e notificações |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | vazio | Servidor SMTP |
| `CORS_ALLOWED_ORIGINS` | vazio | Origens do frontend |
| `SSL_ENABLED`, `SSL_KEYSTORE`, `SSL_KEYSTORE_PASSWORD` | `false` | HTTPS na própria API (PKCS12); a alternativa é um proxy reverso |
| `SPRINGDOC_ENABLED` | `false` | Documentação da API |
| `DATADOG_ENABLED`, `DATADOG_API_KEY` | `false` | Métricas no Datadog |

##  Autenticação

| Método | Rota | Acesso |
|---|---|---|
| POST | `/api/v1/auth/signup` | Público: cria a empresa e o primeiro administrador, inativos até a confirmação do e-mail (`202`, sem token) |
| GET/POST | `/api/v1/auth/verify-email?token=` | Público: link enviado por e-mail; ativa a empresa |
| POST | `/api/v1/auth/verify-email/resend` | Público: reenvia o link (`{"email":...}`, sempre `202`) |
| POST | `/api/v1/auth/login` | Público: e-mail e senha. Senha certa: `202` com `challengeId` e um código de 6 dígitos enviado por e-mail |
| POST | `/api/v1/auth/login/verify` | Público: `{"challengeId":...,"code":"123456"}`. `200` com o access token no corpo e o refresh token no cookie httpOnly; código errado, vencido ou usado: `400` |
| POST | `/api/v1/auth/refresh` | Cookie: novo access token (o refresh token também é trocado). `401` e cookie apagado: entrar de novo |
| POST | `/api/v1/auth/logout` | Cookie: encerra a sessão deste login e apaga o cookie (sempre `204`) |
| POST | `/api/v1/auth/password/forgot` | Público: "esqueci minha senha" (`{"email":...}`, sempre `202`) |
| POST | `/api/v1/auth/password/reset` | Público: senha nova com o token do link (`{"token":...,"newPassword":...}`, `204`; link inválido, vencido ou usado: `400`) |
| GET | `/api/v1/auth/cnpj-claims/challenge?cnpj=` | Público: desafio (XML) para reivindicar um CNPJ |
| POST | `/api/v1/auth/cnpj-claims` | Público: cadastro com o CNPJ comprovado pelo e-CNPJ (`{"company":{...cadastro...},"proof":{...}}`, `202`) |
| GET | `/api/v1/company` | `ROLE_ADMIN`: dados da empresa e situação da comprovação do CNPJ |
| GET/POST | `/api/v1/company/cnpj-proof/challenge` e `/api/v1/company/cnpj-proof` | `ROLE_ADMIN`: comprova o CNPJ com o certificado e-CNPJ |
| GET/POST | `/api/v1/users` | `ROLE_ADMIN` |
| PUT | `/api/v1/users/{id}` | `ROLE_ADMIN`: perfil e situação (`{"role":"ROLE_USER","active":false}` no desligamento) |
| POST | `/api/v1/users/{id}/password` | `ROLE_ADMIN`: define uma senha nova (`newPassword`) |
| GET | `/api/v1/users/me` | Qualquer usuário: dados de quem está logado (`id`, `username`, `email`, `role`) e da empresa (`company`) |
| POST | `/api/v1/users/me/password` | Qualquer usuário: troca a própria senha (`currentPassword`, `newPassword`) e recebe uma sessão nova; as outras sessões dele caem |
| POST/PUT | Produtos, variações, locais de estoque, fornecedores, fichas técnicas, maquininhas e taxas | `ROLE_ADMIN` |
| POST | `/api/v1/purchases/nfe` e `/api/v1/purchases/{id}/receive` | `ROLE_ADMIN` (entradas de estoque por compra) |
| Todos | `/api/v1/fiscal/**`, `/api/v1/pending/**`, `/api/v1/reports/**`, `/api/v1/payment-integrations/**` e `/api/v1/payments/receivables` | `ROLE_ADMIN` |
| POST | Inventário de estoque, cancelamento de venda, compra ou ordem de produção, estorno confirmado, cancelamento e correção de nota | `ROLE_ADMIN` |
| GET | Demais rotas de `/api/**` | Qualquer usuário autenticado |
| POST/PUT | Demais rotas (vendas, clientes, pedidos de compra, movimentações, produção) | `ROLE_ADMIN` e `ROLE_USER` |
| DELETE | `/api/**` | `ROLE_ADMIN` |

Cadastro: o e-mail informado recebe um link (`AUTH_VERIFY_URL`, padrão `PUBLIC_BASE_URL` + `/api/v1/auth/verify-email`) que vale 48 horas e uma única vez. Até a confirmação, o login com a senha certa responde `403`; sem confirmação no prazo, a empresa e o usuário são apagados e o CNPJ e o e-mail ficam livres de novo. Cadastro com e-mail que já tem conta recebe a mesma resposta `202` de um cadastro novo e não cria nada: o dono do endereço recebe um aviso (ou o link de novo, se o cadastro dele ainda está pendente). Cada endereço recebe no máximo um e-mail de conta a cada 10 minutos. CNPJ já cadastrado responde `409`. O e-mail confirmado passa a receber os alertas de pendências sem outro link.

**Login e sessão.** O login tem duas etapas: a senha certa gera um código de 6 dígitos enviado ao e-mail da conta (vale 10 minutos, uma vez; 5 erros invalidam o código e é preciso digitar a senha de novo; um login novo invalida o código anterior). O código certo abre a sessão:
- **Access token** (JWT, 15 minutos, `JWT_EXPIRATION`) no corpo da resposta. O frontend guarda **só em memória** e envia em `Authorization: Bearer`.
- **Refresh token** no cookie `erp_refresh`: `HttpOnly` (o JavaScript não lê), `Secure`, `SameSite=Strict`, enviado só para `/api/v1/auth`. O frontend chama `POST /api/v1/auth/refresh` com `credentials: 'include'` ao abrir a página e quando o access token vencer (ou receber `401`).
- O refresh token é trocado a cada uso. A sessão dura 7 dias desde o login (`SESSION_VALIDITY`); renovar não estende. Depois disso, senha e código de novo.
- Reusar um refresh token já trocado (sinal de roubo) derruba a sessão inteira. Duas abas renovando juntas não: dentro de 10 segundos só o segundo pedido é recusado.
- A sessão cai também ao sair, ao trocar ou redefinir a senha, ao desativar o usuário ou a empresa.
- `refresh` e `logout` só aceitam o próprio domínio ou as origens de `CORS_ALLOWED_ORIGINS` (`403` para outros sites). Com `SameSite=Strict`, frontend e API precisam estar no mesmo site (ex.: `app.seudominio.com.br` e `api.seudominio.com.br`; em desenvolvimento, `localhost` com portas diferentes funciona, com `SESSION_COOKIE_SECURE=false` se for http).
- O código exige servidor de e-mail (`SPRING_MAIL_HOST`); sem ele o login responde `503`. `LOGIN_EMAIL_CODE=false` desliga a segunda etapa (só para desenvolvimento).

**Esqueci minha senha.** O pedido responde sempre `202`, no mesmo tempo, tenha o e-mail conta ou não: a busca da conta e o envio do e-mail acontecem em segundo plano. Só conta ativa, de empresa ativa e confirmada, recebe o link (`PASSWORD_RESET_URL`, padrão `PUBLIC_BASE_URL` + `/reset-password`: uma **tela do frontend** que lê `?token=` e envia a senha nova para `POST /api/v1/auth/password/reset`). O link vale 1 hora (`PASSWORD_RESET_VALIDITY`) e uma única vez, e deixa de valer se a senha mudar por outro caminho. Cada endereço recebe no máximo um link a cada 10 minutos. A redefinição encerra as sessões abertas e avisa o dono por e-mail. Ela **não** encurta o bloqueio por senhas erradas: a pessoa espera o fim do prazo (ou um administrador redefine a senha dela, o que libera o bloqueio da conta).

**Comprovação do CNPJ.** Quem prova ser dono do CNPJ é quem tem o certificado digital e-CNPJ da empresa, emitido por uma AC da ICP-Brasil, válido e não revogado hoje e com a mesma raiz de CNPJ (8 primeiros caracteres: matriz e filiais). Há três formas de prova (`proof`):
- arquivo A1 (`certificateBase64` com o `.pfx`/`.p12` e `password`): o sistema confere a senha, a cadeia e se a chave privada corresponde ao certificado. O arquivo e a senha não são gravados;
- desafio assinado (`signedXml`), que serve também para certificado A3 em token ou cartão: baixe o desafio, assine o `infComprovacao` no padrão da NF-e (enveloped, referência `#Id`) com qualquer programa assinador de XML e envie o XML assinado. O desafio vale 30 minutos, é próprio do CNPJ e do uso (a empresa logada ou uma reivindicação) e não pode ser adulterado;
- cadastro do certificado A1 para emitir notas (`PUT /api/v1/fiscal/certificate`): se o certificado for da ICP-Brasil, comprova o CNPJ automaticamente.

**CNPJ cadastrado por outra pessoa.** Se o CNPJ já tem conta mas essa conta nunca comprovou ser a dona, o `409` do cadastro indica a reivindicação. A reivindicação cria um cadastro com o CNPJ já comprovado. Quando o e-mail é confirmado, ela fica com o CNPJ, e a conta anterior é desativada (os dados são preservados e ninguém da outra conta os vê), com aviso por e-mail aos administradores dela. Uma conta que já comprovou o CNPJ não pode ser tomada. Entre reivindicações pendentes, fica com o CNPJ a primeira a confirmar o e-mail; as outras não são ativadas (`409` no link). A comprovação não é obrigatória para usar o sistema: ela protege contra a tomada do CNPJ. Contas desativadas assim só voltam pelo suporte da plataforma, direto no banco (`tenant.displaced_at`).

Envie o token em `Authorization: Bearer <accessToken>`. Ele identifica a empresa, e cada empresa só acessa os próprios dados. A cada requisição o token é conferido com o cadastro: usuário desativado, com outro perfil, com a senha trocada depois da emissão ou de empresa inativa recebe `401` na hora, sem esperar o token expirar. O administrador não pode tirar o próprio acesso, então a empresa nunca fica sem administrador.

### Integração com o frontend

- **CORS:** `CORS_ALLOWED_ORIGINS` recebe as origens do frontend separadas por vírgula (ex.: `https://app.seudominio.com.br,http://localhost:5173`). Vazio (padrão): nenhuma origem externa, para quando o frontend é servido pelo mesmo domínio da API. O access token vai no header `Authorization` e o refresh token no cookie `erp_refresh`, aceito só das origens listadas; o header `Content-Disposition` dos CSV fica visível ao navegador.
- **Contrato da API:** desligado por padrão e também na homologação (o Caddy bloqueia as rotas). Rode a API localmente com `SPRINGDOC_ENABLED=true`: o OpenAPI 3 sai em `/v3/api-docs` (para gerar tipos e client, ex.: `npx openapi-typescript http://localhost:8080/v3/api-docs -o api.d.ts`) e a documentação navegável em `/swagger-ui.html`.
- **Erros:** sempre `application/problem+json` (RFC 9457) com `status`, `title` e `detail`. Erros de validação (`400`) trazem também `errors`: `[{"field":"email","message":"..."}]`, com o caminho do campo (ex.: `items[0].quantity`) para marcar no formulário.

> Entidades novas de negócio devem estender `TenantEntity`. SQL nativo não recebe o filtro de empresa automaticamente.

##  Estoque

| Método | Rota | Descrição |
|---|---|---|
| GET/POST/PUT | `/api/v1/products` | Produtos com suas características e variações |
| POST/PUT | `/api/v1/products/{id}/variants` | Variações: SKU, código de barras (EAN), preço e estoque mínimo próprios |
| GET | `/api/v1/products/variants/lookup?code=` | Busca uma variação pelo SKU ou código de barras |
| GET/POST/PUT | `/api/v1/warehouses` | Locais de estoque: `STORE`, `WAREHOUSE` ou `FACTORY` (desative com `active: false`) |
| POST | `/api/v1/stock/entries` | Entrada |
| POST | `/api/v1/stock/exits` | Saída: recusada com 422 se o saldo ficaria negativo |
| POST | `/api/v1/stock/transfers` | Transferência entre locais |
| POST | `/api/v1/stock/adjustments` | Inventário: informa a quantidade contada (`ROLE_ADMIN`) |
| GET | `/api/v1/stock/balances` | Saldos, filtrando por `productId`, `variantId`, `warehouseId` e `belowMinimum=true` |
| GET | `/api/v1/stock/lots` | Lotes com saldo, por validade (`expiringWithinDays` mostra também os vencidos) |
| GET | `/api/v1/stock/movements` | Histórico paginado (`page`, `size` até 100) |

O estoque é controlado por **variação**. Exemplo: o produto "Capinha iPhone 08", com a característica `Cor`, tem as variações SKU `01` (Azul) e SKU `02` (Vermelha). A descrição de cada variação é gerada a partir do nome e das características ("Capinha iPhone 08 Azul"). Um produto sem características tem uma única variação.

O saldo só muda por movimentação, e cada movimentação é gravada no histórico, que não pode ser editado. Para corrigir um erro, registre uma nova movimentação.

##  Lotes e validade

Produtos com `lotControlled: true` exigem lote (e validade, quando houver) em toda entrada. Saídas sem lote informado (vendas, consumo da produção, transferências) seguem **FEFO**: sai primeiro o lote que vence primeiro, e lotes vencidos nunca saem automaticamente. Para descartar um lote vencido, informe `lotCode` na saída.

##  Fornecedores

| Método | Rota | Descrição |
|---|---|---|
| GET/POST | `/api/v1/supplier` | Lista (`?q=` nome ou CNPJ, paginado) e cadastra |
| GET/PUT | `/api/v1/supplier/{id}` | Consulta e altera |
| DELETE | `/api/v1/supplier/{id}` | Exclui (`ROLE_ADMIN`) |

##  Produção (indústria)

| Método | Rota | Descrição |
|---|---|---|
| GET/PUT | `/api/v1/production/boms/{variantId}` | Ficha técnica de um produto acabado: insumos para `outputQuantity` unidades |
| GET/POST | `/api/v1/production/orders` | Ordens de produção: os insumos são calculados pela ficha técnica |
| POST | `/api/v1/production/orders/{id}/complete` | Consome os insumos e dá entrada no produto acabado (tudo ou nada) |
| POST | `/api/v1/production/orders/{id}/cancel` | Cancela uma ordem planejada |

O custo do produto acabado é calculado pelo custo médio dos insumos consumidos.

##  Clientes

| Método | Rota | Descrição |
|---|---|---|
| GET/POST | `/api/v1/customers` | Lista (`?name=` ou `?document=`) e cadastra; CPF/CNPJ validado e único por empresa |
| GET/PUT | `/api/v1/customers/{id}` | Consulta e altera |
| DELETE | `/api/v1/customers/{id}` | Anonimiza os dados pessoais (LGPD), mantendo o histórico de vendas (`ROLE_ADMIN`) |

A venda aceita `customerId` opcional e `GET /api/v1/sales?customerId=` lista as compras do cliente.

##  Importação de NF-e de compra

`POST /api/v1/purchases/nfe` com `warehouseId` e o XML autorizado (`nfeProc`) cria um pedido de compra em rascunho; a entrada no estoque é feita pelo `/receive`, como em qualquer compra.

- A chave de acesso é conferida (dígito, CNPJ, série e número), a nota precisa estar autorizada (cStat 100) e ser destinada à empresa; a mesma nota não é importada duas vezes.
- O fornecedor é cadastrado automaticamente pelo CNPJ do emitente, se ainda não existir.
- Itens são ligados ao estoque pelo de-para salvo, pelo código de barras ou pelo `mappings` enviado (com `factor` para conversão, ex.: 1 CX = 12 UN). Itens sem vínculo voltam em `unmatchedItems`.
- O custo inclui frete, seguro, outras despesas, IPI e ICMS ST, menos o desconto. Lotes e validades vêm do grupo `rastro`.

**Assinatura digital do XML.** Só entra XML assinado pelo emitente:
- a assinatura precisa cobrir exatamente o `infNFe` (referência `#NFe...`, transformações enveloped + C14N, RSA-SHA1 ou RSA-SHA256), e qualquer alteração depois da assinatura recusa a nota;
- o certificado precisa ter sido emitido por uma AC da ICP-Brasil e estar válido na data de emissão (`dhEmi`);
- o CNPJ do certificado precisa ter a mesma raiz (8 primeiros caracteres) do CNPJ do emitente.

**Revogação (LCR).** Cada certificado da cadeia, exceto a raiz, é conferido na lista de certificados revogados que a AC emissora publica, no endereço HTTP que vem no próprio certificado:
- a LCR só é usada se o nome e a assinatura forem da AC emissora (uma lista trocada no caminho não passa) e se estiver em vigor. Ela fica em memória até a próxima atualização anunciada nela;
- na NF-e, um certificado revogado depois da emissão da nota não a invalida (troca de certificado é comum). Revogado antes da emissão, ou revogado por comprometimento da chave em qualquer data, recusa a nota (`422`);
- na comprovação do CNPJ, qualquer revogação recusa;
- se a AC estiver fora do ar, vale a cópia vencida há até 12 horas (`ICP_BRASIL_CRL_STALE_GRACE`). Sem cópia utilizável, a resposta é `503` com `Retry-After`, e a mesma LCR só é tentada de novo depois de 1 minuto;
- `ICP_BRASIL_CRL_FAIL_OPEN=true` aceita o certificado quando a LCR não pode ser baixada (registra aviso); `ICP_BRASIL_CRL_ENABLED=false` desliga a consulta.

O servidor precisa de acesso HTTP de saída aos repositórios das ACs (cada AC tem o seu). As LCRs de ACs que emitem e-CNPJ têm de dezenas de KB a alguns MB (limite de 50 MB). As mesmas raízes e a mesma consulta valem para a comprovação do CNPJ (seção Autenticação). As raízes e ACs ficam em `src/main/resources/icp-brasil/` (`roots.pem` com as raízes v5, v6, v10, v11 e v12; `intermediates.pem` com as ACs em vigor) e podem ser trocadas por `ICP_BRASIL_TRUST_ROOTS` e `ICP_BRASIL_INTERMEDIATES` (ex.: `file:/etc/erp/icp/roots.pem`). Para atualizar quando o ITI credenciar ACs novas: baixe `https://acraiz.icpbrasil.gov.br/credenciadas/CertificadosAC-ICP-Brasil/ACcompactado.zip`, confira o SHA-512 em `hashsha512.txt` no mesmo endereço, separe raízes (autoassinadas) e intermediárias em PEM e rode `IcpBrasilBundleTest`, que confere que toda AC encadeia até uma raiz.

| Raiz | SHA-256 |
|---|---|
| v5 | `CAA53FC6091C6951887C976E378F6EF89AA6377C55D97B6475422B71ED7E9B17` |
| v6 | `3BDB9B509352F1D3D71C2BF64D9A38A4E6CEBDA27809D77F7AC476CBDE6E314A` |
| v10 | `6E0BFF069A26994C15DE2C4888CC54AF84882E5495B7FBF66BE9CCFFEC7489F6` |
| v11 | `1406710058180FA4081AAB3F246F1702429C552A11FA3143B84C88CB3AB8E5E7` |
| v12 | `D8478E37CE19C690CF657381E68FE600E4E1A042536830F06847E03E554C4B01` |

##  Maquininhas de cartão

Cada loja conecta a própria conta da adquirente; o sistema valida as credenciais chamando a adquirente antes de gravar, e guarda tudo cifrado (AES-256-GCM).

| Adquirente | Integração |
|---|---|
| Mercado Pago Point | Cobrança enviada para a maquininha escolhida (API Orders); importa as maquininhas da conta |
| Stone (Connect 2.0) | Cobrança enviada pelo número de série da maquininha (API Pagar.me Core v5) |
| Cielo Smart (LIO) | Pedido liberado nas maquininhas Cielo Smart do estabelecimento (Order Manager) |
| PagBank, Rede, Getnet, Safrapay | Sem API pública de maquininha em nuvem: registre o comprovante (bandeira, parcelas, NSU) no pagamento da venda |

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/v1/payment-integrations/providers` | Adquirentes e campos de credencial de cada uma |
| PUT | `/api/v1/payment-integrations/{acquirer}` | Conecta/atualiza a conta (valida na adquirente); devolve a URL de notificação |
| GET | `/api/v1/payment-integrations` | Contas conectadas |
| POST | `/api/v1/payment-integrations/{acquirer}/validate` | Confere de novo as credenciais gravadas |
| POST | `/api/v1/payment-integrations/{acquirer}/terminals/sync` | Importa as maquininhas (Mercado Pago) |
| GET/POST/PUT | `/api/v1/payment-terminals` | Maquininhas da loja |
| GET | `/api/v1/sales/{id}/payment` | Situação do pagamento na maquininha |
| POST | `/api/v1/sales/{id}/payment/cancel` | Cancela a cobrança e desfaz a venda |
| GET/POST/PUT/DELETE | `/api/v1/payment-fees` | Taxas (MDR) e prazo de recebimento por adquirente |
| GET | `/api/v1/payments/receivables?from=&to=` | Recebíveis previstos por data, para conciliação |

Uma venda com `terminalId` no pagamento fica `AWAITING_PAYMENT` (estoque reservado) até a adquirente aprovar; recusada, cancelada ou expirada (`PAYMENT_CHARGE_TIMEOUT`, padrão 15 min), a venda é desfeita. A notificação da adquirente só dispara uma consulta ao status na própria adquirente. Configure `PUBLIC_BASE_URL` com o endereço público da API e, para a Stone, `STONE_SERVICE_REFERER_NAME` (identificador de parceiro da homologação).

##  Docker e homologação

- `Dockerfile` na raiz: imagem com JRE 17, usuário sem privilégios, jar em camadas e health check embutido.
- `deploy/homolog/`: ambiente completo de homologação (API, PostgreSQL 16, HTTPS automático e backup diário) com passo a passo em `deploy/homolog/README.md`.
- `FISCAL_ALLOW_PRODUCTION=false` impede qualquer loja de emitir nota em produção naquele servidor.

##  CI e dependências

- `.github/workflows/ci.yml`: compila e roda os testes em todo push na `main` e em todo PR; em PR, barra dependência nova com vulnerabilidade alta ou crítica; em push, envia o grafo completo de dependências (incluindo as transitivas) ao GitHub.
- `.github/dependabot.yml`: toda segunda, 6h, um PR agrupado com as atualizações minor/patch do Maven e outro com as das ações do CI. Versões major (ex.: Spring Boot 5) ficam de fora e são feitas manualmente.
- No GitHub, em Settings → Code security, ligue Dependency graph, Dependabot alerts e Dependabot security updates.

##  Segurança operacional

- Limites por IP: 30 logins por minuto (`LOGIN_RATE_LIMIT_PER_MINUTE`; dimensione pelo maior número de funcionários que entram juntos atrás do mesmo IP de uma loja), 30 envios do código de login por minuto, 120 renovações de sessão (ou saídas) por minuto, 5 cadastros de empresa, 5 pedidos de nova senha e 5 reenvios do link de confirmação ou reivindicações de CNPJ (somados) por hora, 120 notificações de adquirentes por minuto, 10 trocas da própria senha por minuto (`PASSWORD_CHANGE_RATE_LIMIT_PER_MINUTE`), 30 redefinições de senha por minuto e 30 acessos por minuto, somados, aos links de confirmação (cadastro e alertas) e ao desafio de reivindicação de CNPJ (`429` com `Retry-After`). A contagem é por instância: com várias instâncias, limite também no proxy/WAF.
- Senha errada: 3 tentativas no mesmo e-mail a partir do mesmo IP bloqueiam esse IP por 3 horas (`LOGIN_MAX_FAILURES`, `LOGIN_BLOCK_DURATION`; o dono da conta continua entrando de outro lugar). A contagem fica em memória: reiniciar a API zera os bloqueios; 20 tentativas vindas de vários IPs travam a conta por 15 minutos. A resposta é sempre `401 Invalid credentials`.
- Corpo da requisição limitado a 2 MB (`MAX_REQUEST_SIZE`, resposta `413`).
- Atrás de proxy reverso/balanceador defina `FORWARD_HEADERS_STRATEGY=native` para o IP real do cliente e o HSTS.
- Cabeçalhos: `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'`, `Referrer-Policy: no-referrer`, `X-Content-Type-Options`, `X-Frame-Options` e HSTS em HTTPS.
- Cancelar compra ou ordem de produção exige `ROLE_ADMIN`, como cancelar venda.
- Pool de conexões: `DB_POOL_SIZE` (padrão 10). O login confere a senha (BCrypt) sem segurar conexão do banco: uma onda de logins não deixa o resto da API esperando conexão.
- Várias instâncias: as tarefas agendadas (resumo de alertas, foto do estoque, acompanhamento de notas e cobranças, limpeza de cadastros) rodam em uma instância por vez, com trava na tabela `shedlock` (ShedLock, horário do banco). Se a instância cair no meio, a trava expira sozinha.
- Health check público, só com o status: `GET /actuator/health`, `/actuator/health/liveness` (processo vivo) e `/actuator/health/readiness` (pronto para tráfego, inclui o banco). Os demais endpoints do actuator não são expostos.
- `GET /api/v1/products` é paginado (`page`, `size` até 100) e aceita `q` (parte do nome, ou SKU/código de barras exato).
- `GET /api/v1/supplier` é paginado do mesmo jeito; `q` busca parte do nome ou o CNPJ, com ou sem pontuação.

##  Relatórios

`ROLE_ADMIN`; parâmetros `from` e `to` (datas ISO, até 2 anos) e `warehouseId` opcional. Somente vendas concluídas. `format=csv` baixa a planilha (separador `;`, vírgula decimal) em `sales`, `products` e `stock-turnover`. Em `sales`, o agrupamento por dia aceita até 366 dias.

| Rota | Conteúdo |
|---|---|
| `GET /api/v1/reports/overview` | totais do período comparados ao período anterior de mesmo tamanho, 5 produtos que mais faturaram e valor do estoque |
| `GET /api/v1/reports/sales?groupBy=DAY\|WEEK\|MONTH` | vendas, bruto, descontos, faturamento, custo, margem e ticket médio por período; pagamentos por forma e adquirente com taxas e líquido |
| `GET /api/v1/reports/products` | quantidade, faturamento (com rateio do desconto da venda), custo e margem por variação, com curva ABC (A até 80% do faturamento acumulado, B até 95%, C o restante) |
| `GET /api/v1/reports/stock-turnover` | saldo e valor em estoque (custo médio atual), custo das vendas, giro (custo das vendas ÷ valor em estoque), dias de cobertura e produtos sem venda |

###  Foto diária do estoque

Às 00h15 (`app.snapshots.cron`) o sistema grava o saldo, o custo médio e o valor de cada variação em cada local no fim do dia anterior; recupera até 7 dias se o servidor ficou fora e guarda 3 anos (`app.snapshots.retention-days`).

- `GET /api/v1/reports/stock-position?date=`: estoque em uma data (`LIVE` hoje, `SNAPSHOT` pela foto, `LEDGER` reconstruído pelas movimentações).
- `GET /api/v1/reports/stock-value-history?from&to`: valor em estoque dia a dia e dias sem foto.
- `POST /api/v1/reports/stock-snapshots/backfill` `{"from","to"}`: cria fotos de dias passados. A quantidade é exata (reconstruída pelas movimentações); o custo usa o custo médio atual e fica marcado `costEstimated`. Até 400 dias por pedido.
- O giro passa a usar o valor médio diário do estoque no período (`stockBasis: AVERAGE`) quando há fotos.

##  Painel de pendências

`GET /api/v1/pending` (`ROLE_ADMIN`) lista o que exige ação, do crítico ao informativo, com onde resolver (`resource` + `resourceId`):

| Severidade | Pendências |
|---|---|
| Crítico | certificado vencido, conexão com o emissor inválida, estorno a fazer na maquininha, conta de adquirente recusando credenciais, lote vencido com saldo, NFC-e em contingência há mais de 24 h |
| Atenção | certificado vencendo (30 dias), emissor não conectado, nota sem resposta há mais de 15 min, venda com nota rejeitada e não reemitida, cobrança parada na maquininha, lote vencendo |
| Informativo | NFC-e em contingência recente, estoque abaixo do mínimo |

- Estorno feito na maquininha: `POST /api/v1/sales/{id}/payment/refund-done`.
- Resumo diário por e-mail (8 h, `ALERTS_CRON`) aos administradores ativos e até 5 destinatários extras, só com itens críticos ou de atenção e sem repetir o mesmo conteúdo por 3 dias. Configuração em `GET/PUT /api/v1/pending/alert-settings`; `POST /api/v1/pending/alerts/send` envia na hora (no máximo uma vez a cada 10 minutos por empresa, `429` antes disso).
- Cada endereço só recebe alertas depois de confirmar pelo link enviado por e-mail: o e-mail de confirmação tem texto fixo, sem nada escrito pela empresa. Salvar a configuração envia o link aos endereços novos; `POST /api/v1/pending/alert-settings/confirmations` reenvia aos pendentes (um por endereço a cada 24 h, até 20 por empresa a cada 24 h). A resposta mostra `recipients` (confirmados) e `pendingRecipients`. O link (`ALERTS_CONFIRM_URL`, padrão `PUBLIC_BASE_URL` + `/api/v1/alert-recipients/confirm`) vale 7 dias e uma única vez.
- SMTP: `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT` (padrão 587), `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `ALERTS_FROM` (STARTTLS obrigatório). Sem `SPRING_MAIL_HOST` o resumo é só registrado no log.

##  NF-e e NFC-e

Cada loja conecta o próprio emissor; a emissão (XML, assinatura, SEFAZ, contingência, DANFE) é feita pelo emissor em nuvem.

1. `PUT /api/v1/fiscal/settings`: ambiente (homologação/produção), regime tributário, inscrição estadual, endereço e CSC da NFC-e.
2. `PUT /api/v1/fiscal/certificate`: certificado A1 (`.pfx` em Base64 + senha). O sistema confere senha, chave privada, validade, uso para assinatura e se o e-CNPJ é da empresa; arquivo e senha ficam cifrados.
3. Emissor (Focus NFe):
   - conta própria da loja: `PUT /api/v1/fiscal/emitter` com os tokens (validados no emissor);
   - ou conta de revenda da plataforma (`FOCUS_NFE_MASTER_TOKEN`): `POST /api/v1/fiscal/emitter/register` cadastra a empresa e o certificado no emissor.
4. `POST /api/v1/sales/{id}/fiscal-document`: emite NFC-e (ou NF-e para cliente pessoa jurídica). `GET /api/v1/fiscal-documents/{id}` acompanha; `POST /api/v1/fiscal-documents/{id}/cancel` cancela com justificativa (`ROLE_ADMIN`).

Complementos (`ROLE_ADMIN`):
- `GET /api/v1/fiscal/status`: o que falta para emitir e avisos; o certificado é sinalizado 30 dias antes de vencer e, vencido, bloqueia a emissão.
- `POST /api/v1/fiscal-documents/{id}/correction`: carta de correção da NF-e (15 a 1000 caracteres, até 20 por nota; vale a última).
- `POST /api/v1/fiscal/number-voids`: inutilização de números pulados (NF-e ou NFC-e), até 10.000 por pedido.
- Contingência da NFC-e: com a SEFAZ fora do ar o emissor emite offline (`offlineContingency`) e efetiva depois; o sistema acompanha até `contingencyConfirmed`. Na conta própria da loja, ative a contingência offline no painel da Focus NFe.

Produtos precisam de NCM; origem, CFOP (padrão 5102, 6xxx fora do estado), CEST e CSOSN/CST ficam em `fiscal` no cadastro do produto. Uma venda com nota autorizada só é cancelada depois de cancelar a nota.

##  Compras e vendas

| Método | Rota | Descrição |
|---|---|---|
| GET/POST | `/api/v1/purchases` | Pedidos de compra (rascunho) |
| POST | `/api/v1/purchases/{id}/receive` | Recebe: entrada no estoque e recálculo do custo médio |
| POST | `/api/v1/purchases/{id}/cancel` | Cancela um rascunho |
| GET/POST | `/api/v1/sales` | Vendas: baixa o estoque; a soma dos pagamentos deve ser igual ao total |
| POST | `/api/v1/sales/{id}/cancel` | Cancela e devolve ao estoque (`ROLE_ADMIN`, motivo obrigatório) |

Compras e vendas são numeradas em sequência por empresa (1, 2, 3...). Cada venda guarda o custo médio do momento para cálculo de margem.

##  Segurança

- **Transporte:** HTTPS só com TLS 1.3/1.2 e cifras AES-GCM com troca de chaves efêmera (ECDHE/X25519).
- **Login:** JWT RS256, assinado com a chave privada e verificado com a pública; tokens com outro algoritmo são recusados.
- **Dados pessoais:** CPF e contatos de pessoas físicas são gravados com AES-256-GCM (IV novo a cada gravação) e indexados por HMAC-SHA256 para busca e unicidade.
- **Aleatoriedade:** IVs e sal das senhas vêm de um `SecureRandom` Hash_DRBG/SHA-512 (NIST SP 800-90A); senhas com BCrypt custo 12.

##  Roadmap

- [x] Multi-tenancy (isolamento de dados por cliente)
- [x] Compras, vendas, lotes e produção
- [x] Emissão de NF-e / NFC-e por emissor conectado pela loja (Focus NFe)
- [ ] Versão desktop (avaliando Electron, Tauri, PWA ou .NET MAUI/WebView2)
- [x] Relatórios de vendas e estoque, com exportação CSV
- [ ] Dashboards de estoque no frontend
- [ ] Vínculo de produtos a fornecedores pela API
- [ ] Leitura de QR Code no checkout: o código deve levar só o SKU, nunca o preço (a busca por SKU ou código de barras já existe em `/api/v1/products/variants/lookup`)

##  Licença

Licença ainda não definida.

##  Contato

Desenvolvido por **[Coelho Techne](https://github.com/Coelho-Techne)**
✉️ coelhotechne@outlook.com.br
