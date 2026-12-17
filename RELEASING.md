# Publicar uma versão no Maven Central

As versões do Heimdall saem no Maven Central como `io.github.fischerrobson:heimdall-core`,
`heimdall-docker`, `heimdall-cache`, `heimdall-hibernate`, `heimdall-health`, `heimdall-kubernetes`, `heimdall-quarkus`, `heimdall-quarkus-deployment`, `heimdall-common` e `heimdall-spring-boot-starter` (mais o pom pai `heimdall`). Quem usa só adiciona a
dependência: não precisa de token nem de repositório extra.

Quem publica é o `.github/workflows/release.yml`. Uma release no Central é **permanente**:
não dá para apagar nem substituir uma versão. Para corrigir, publique outra (`0.2.1`).

---

## Configuração (uma vez só)

### 1. Conta e namespace no Central Portal

1. Entre em <https://central.sonatype.com> com **"Sign in with GitHub"** usando a conta
   `FischerRobson`. O namespace `io.github.fischerrobson` é criado e verificado sozinho
   (confira em *Namespaces*).
2. Em *Account → Generate User Token*, gere um token. Ele vem como um par
   **username/password** (não é o seu login). Guarde os dois.

### 2. Chave GPG para assinar

O Central só aceita artefatos assinados, e a chave pública precisa estar num keyserver.

```bash
gpg --full-generate-key                 # RSA 4096 (ou ed25519), com senha
gpg --list-secret-keys --keyid-format=long
#   sec   rsa4096/ABCDEF1234567890 ...   ← o id da chave
gpg --keyserver keys.openpgp.org --send-keys ABCDEF1234567890
gpg --keyserver keyserver.ubuntu.com --send-keys ABCDEF1234567890
gpg --armor --export-secret-keys ABCDEF1234567890 > heimdall-signing-key.asc
```

O `keys.openpgp.org` manda um e-mail para confirmar o endereço da chave; confirme.
Depois de cadastrar o secret abaixo, **apague o `heimdall-signing-key.asc`**.

### 3. Secrets do repositório

Em GitHub → repositório → *Settings → Secrets and variables → Actions → New repository secret*:

| Secret | Valor |
|---|---|
| `MAVEN_CENTRAL_USERNAME` | username do token do passo 1 |
| `MAVEN_CENTRAL_PASSWORD` | password do token do passo 1 |
| `GPG_PRIVATE_KEY` | conteúdo inteiro do `heimdall-signing-key.asc` (com as linhas `-----BEGIN/END PGP PRIVATE KEY BLOCK-----`) |
| `GPG_PASSPHRASE` | senha da chave |

### 4. Ensaio

Em *Actions → Release → Run workflow*, rode com a versão sugerida (`0.0.0-dryrun`). É o
mesmo build, com testes e assinatura, mas **nada é enviado**. Se passar, os secrets e a
chave estão certos. Os jars assinados ficam como artefato da execução por 7 dias.

---

## Publicar uma versão

1. No `CHANGELOG.md`, renomeie `## [Unreleased]` para `## [0.2.0] - AAAA-MM-DD` e abra
   um `## [Unreleased]` vazio acima. O workflow **recusa** a tag se a seção da versão
   não existir: é ela que vira a descrição da GitHub Release.
2. Commit e push na `master`.
3. Crie e envie a tag (precisa apontar para um commit da `master`):
   ```bash
   git tag v0.2.0
   git push origin v0.2.0
   ```
4. Acompanhe em *Actions*. O workflow:
   1. confere o formato da versão, se a tag está na `master` e se o CHANGELOG tem a seção;
   2. troca a versão dos poms pela da tag (a `master` continua em `-SNAPSHOT`);
   3. builda a UI, compila e roda os testes (se falharem, nada é publicado);
   4. gera os jars de javadoc e sources, assina tudo e envia ao Central;
   5. espera o Central validar e publicar (alguns minutos);
   6. cria a GitHub Release com a seção do CHANGELOG e os jars.
5. A versão aparece em <https://central.sonatype.com/namespace/io.github.fischerrobson>
   logo depois, e no `repo1.maven.org` / busca do Maven em até ~30 minutos.

## Se der errado

- **Falhou antes do upload** (testes, assinatura, versão, CHANGELOG): nada foi publicado.
  Corrija, apague a tag (`git push --delete origin v0.2.0 && git tag -d v0.2.0`) e crie
  de novo.
- **O Central recusou o bundle** (aparece em *Deployments* no Central Portal com o
  motivo): nada foi publicado; corrija e repita como acima.
- **Publicou, mas a GitHub Release falhou**: a versão já está no Central. Crie a release
  à mão a partir da tag, ou rode de novo só esse passo.
- **Token do Central expirou ou foi revogado**: gere outro e atualize os dois secrets.

## Rodando localmente

Sem publicar nada (precisa de um `settings.xml` com um server `central`, mesmo com
credenciais falsas):

```bash
./mvnw -Prelease deploy -pl heimdall-core,heimdall-docker,heimdall-cache,heimdall-hibernate,heimdall-health,heimdall-kubernetes,heimdall-quarkus,heimdall-quarkus-deployment,heimdall-spring-boot-starter -am \
  -Dheimdall.release.dry-run=true -Dgpg.skip
```

Com uma versão `-SNAPSHOT` (a da `master`) o plugin do Central ignora o dry run e tenta
enviar para o repositório de snapshots; use uma versão fixa (`versions:set`) para ensaiar.
