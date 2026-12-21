# Ambiente de homologação

API + PostgreSQL 16 + HTTPS automático (Caddy/Let's Encrypt) + backup diário, num servidor com Docker.
Nesta instância **nenhuma loja consegue emitir nota fiscal em produção** (`FISCAL_ALLOW_PRODUCTION=false`).

## Requisitos

- Servidor Linux com Docker Engine e o plugin Compose (2 vCPU e 2 GB de RAM bastam para homologar).
- Um domínio (ex.: `homolog.seudominio.com.br`) com registro DNS apontando para o servidor.
- Portas 80 e 443 abertas (o Let's Encrypt valida pela 80). A 8080 e a 5432 não são publicadas.

## Primeira subida

```bash
git clone <repositório> && cd inventory_management_ctp/deploy/homolog
cp .env.example .env          # preencha; NUNCA commite o .env
chmod 600 .env

# Chaves do token (diferentes das de produção)
mkdir -p secrets
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out secrets/jwt-private.pem
openssl pkey -in secrets/jwt-private.pem -pubout -out secrets/jwt-public.pem
chmod 644 secrets/*.pem       # a API roda como usuário sem privilégios (uid 10001) e precisa ler

# Senha do banco e chaves de criptografia: gere e cole no .env
openssl rand -base64 24       # POSTGRES_PASSWORD
openssl rand -base64 32       # DATA_ENCRYPTION_KEY
openssl rand -base64 32       # BLIND_INDEX_KEY

docker compose --env-file .env up -d --build
docker compose logs -f app    # aguarde "Started InventoryManagementCtpApplication"
curl https://homolog.seudominio.com.br/actuator/health/readiness   # {"status":"UP"}
```

Guarde `DATA_ENCRYPTION_KEY`, `BLIND_INDEX_KEY` e as chaves do token num cofre de senhas.
Sem elas os dados pessoais cifrados ficam ilegíveis, mesmo com o backup em mãos.

## Atualizar para uma nova versão

```bash
git pull && docker compose --env-file .env up -d --build app
```

As migrações do banco (Flyway) rodam sozinhas na subida. Rode um backup antes (`docker compose exec backup sh /usr/local/bin/backup.sh once`).

## Backup e restauração

- Um backup ao subir e depois todo dia às `BACKUP_HOUR` (3h), em `BACKUP_HOST_DIR` (`./backups`), mantidos por `BACKUP_KEEP_DAYS` (14) dias.
- Cada arquivo é conferido com `pg_restore --list` depois de gravado; backup interrompido nunca fica com nome de válido.
- **Copie a pasta de backups para fora do servidor** (outro provedor ou bucket). Backup só no mesmo disco não protege contra perda do servidor.

Restaurar (substitui o banco atual):

```bash
docker compose stop app
docker compose exec -T db sh -c 'dropdb -U "$POSTGRES_USER" --if-exists "$POSTGRES_DB" && createdb -U "$POSTGRES_USER" "$POSTGRES_DB"'
docker compose exec -T db sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --no-owner' < backups/erp-AAAAMMDD-HHMMSS.dump
docker compose start app
```

Teste uma restauração ao menos uma vez por mês, num banco separado.

## Homologando as integrações

| Integração | Como testar sem efeito real |
|---|---|
| Focus NFe | A loja cadastra o **token de homologação** da Focus em `PUT /api/v1/fiscal/emitter` e configura `environment: HOMOLOGATION`. As notas são autorizadas pela SEFAZ de homologação, sem validade jurídica. Produção é recusada neste servidor. |
| Mercado Pago Point | Credenciais de **usuário de teste** do Mercado Pago, cadastradas pela loja. O endereço de notificação usa `PUBLIC_BASE_URL` (o seu domínio HTTPS). |
| Stone / Cielo | Peça ao provedor o acesso de sandbox e informe a URL em `APP_PAYMENTS_STONEURL` / `APP_PAYMENTS_CIELOURL` no `.env`. |
| E-mail | Preencha `SPRING_MAIL_*` com um SMTP de teste e dispare `POST /api/v1/pending/alerts/send`. |

## Segurança do ambiente

- A API roda como usuário sem privilégios, com sistema de arquivos somente leitura, sem capabilities do Linux e limite de 1 GB de memória.
- O banco fica numa rede interna do Docker, sem acesso à internet e sem porta publicada.
- O Caddy entrega HTTPS com HSTS, repassa o IP real do cliente (limite de tentativas por IP) e bloqueia todo `/actuator` exceto o health.
- Segredos ficam no `.env` e em `secrets/`, ignorados pelo git e fora do contexto da imagem (`.dockerignore`).
