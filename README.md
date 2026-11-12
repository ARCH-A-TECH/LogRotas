# Log Rota – app Android (versão de teste / debug)

Aplicativo de gestão de entregas e estoque em tempo real para **qualquer área de logística** (grãos, alimentos, bebidas, materiais de construção, eletrônicos, químicos e carga geral), com três perfis: Motorista, Supervisor e Gerente. Nasceu do Grand Prix SENAI 2026.2 (caso AgroTocantins Logística).

**Novidades da versão 0.3**
- **Lançamento de entregas pelo supervisor** (o gerente também pode): botão **"Nova entrega"** na aba Entregas e **"Lançar nova entrega"** no Início. O formulário tem cliente, tipo de carga, descrição, unidade e quantidade, cidade e local de coleta, armazém de destino (com a ocupação de cada um), motorista (com veículo, capacidade e entregas abertas) e previsão (hoje ou amanhã + horário).
  - Validações: campos obrigatórios, motorista ativo, previsão no futuro e **carga acima da capacidade do veículo** (convertendo unidades compatíveis, ex.: 30.000 kg cabem num caminhão de 35 t).
  - Avisos que não bloqueiam: destino em nível crítico, motorista sem veículo e carga em unidade que não entra no cálculo de ocupação do armazém.
  - A entrega nasce **pendente**, com número sequencial (#1034, #1035…), o veículo do motorista e o registro "Lançada e atribuída a …" na linha do tempo. **Aparece na hora para o motorista.**
  - No Firebase, o número vem de uma transação no documento `contadores/entregas`, então dois supervisores lançando ao mesmo tempo não repetem número. As regras de segurança só deixam supervisor e gerente lançarem.
- Tocar numa aba da barra inferior agora sempre volta para a tela principal dela.

**Novidades da versão 0.2**
- Nome do app: **Log Rota**. Pacote: `com.logrota.app`
- **Mapa para o motorista** (aba "Mapa" e botão "Ver rota no mapa" na entrega): rota da entrega atual, posição simulada do caminhão, distância total e quanto falta, botão **Navegar**, que abre o app de GPS do celular (Google Maps, Waze etc.), e "Iniciar rota" direto do mapa
- **Unidade de medida da carga:** veículos, armazéns e entregas podem usar toneladas, quilos, pallets, metros cúbicos, litros, volumes/caixas ou contêineres. Unidades da mesma grandeza são convertidas (kg ↔ t, L ↔ m³); uma carga só entra na ocupação do armazém quando a unidade é compatível
- **Tipos de carga:** grãos, alimentos, bebidas, materiais de construção, eletrônicos, químicos e combustíveis, e carga geral

- **Kotlin + Jetpack Compose + Material 3**, MVVM com `StateFlow`
- **Firebase** (Auth + Firestore em tempo real + Cloud Messaging) no **plano gratuito Spark**, sem Cloud Functions
- **Mapa com osmdroid** (OpenStreetMap), com posições simuladas dos caminhões
- **Push real** via relay gratuito no **Cloudflare Workers** (`push-relay/`)
- **Modo demonstração (offline)**: chave na tela de login que usa dados locais, sem internet

> **APK pronto:** o arquivo `Log Rota-debug.apk` entregue junto deste projeto foi compilado **sem** o `google-services.json`. Ele funciona só no **Modo demonstração**: tudo roda no próprio celular, sem tempo real entre aparelhos e sem push real. Para usar o Firebase, siga os passos abaixo e gere o APK de novo.

---

## 1. Logins da demonstração

Senha de todos: **`123456`**

| Usuário | Perfil | Observação |
|---|---|---|
| `joao.silva` | Motorista | #1024 Soja 32 t (pendente), #1025 Arroz e feijão 24 pallets, #1026 Cimento 20 t (concluída) |
| `carlos.souza` | Motorista | #1028 Milho 25 t (em rota, atrasada) e #1031 Eletrodomésticos 18 pallets |
| `pedro.lima`, `rafael.alves`, `lucas.ferreira` | Motorista | |
| `marcos.rocha` | Motorista | **Desativado** (mostra o erro de usuário desativado) |
| `ana.costa` | Supervisor | |
| `roberto.mendes` | Gerente | |

Na tela de login também há os atalhos **Entrar como Motorista / Supervisor / Gerente**.

**Tela escondida "Popular dados de demonstração":** toque **5 vezes no logotipo** do login (só no APK de debug). Ela cria ou restaura todos os dados no Firebase e também restaura o Modo demonstração. Use antes de cada apresentação.

---

## 2. Configurar o Firebase (uma vez, plano Spark)

1. Acesse <https://console.firebase.google.com> → **Adicionar projeto**. O Google Analytics é opcional e pode ficar desligado.
2. No projeto: **Adicionar app → Android**
   - Nome do pacote: **`com.logrota.app`** (exatamente assim)
   - Apelido: Log Rota. O SHA-1 não é necessário.
3. Baixe o **`google-services.json`** e coloque em **`app/google-services.json`**. Ele **não** vai para o Git.
4. **Authentication → Começar → E-mail/senha → Ativar.**
5. **Firestore Database → Criar banco de dados → modo de produção** → região `southamerica-east1` (São Paulo).
6. Publique as regras e os índices (precisa do Node.js instalado):
   ```bash
   npx firebase-tools@13.29.1 login
   npx firebase-tools@13.29.1 use --add        # escolha o projeto criado
   npx firebase-tools@13.29.1 deploy --only firestore:rules,firestore:indexes
   ```
   Alternativa sem terminal: copie o conteúdo de `firestore.rules` para **Firestore → Regras → Publicar**.
7. Gere o APK de novo (seção 4), instale e, na tela de login, toque 5 vezes no logotipo → **Popular / restaurar no Firebase**.

### Como o app funciona sem plano pago
- **Desativar usuário:** o gerente grava `ativo = false` no cadastro (`usuarios/{uid}`). O login confere esse campo; quem é desativado durante o uso é deslogado na hora (o app observa o próprio cadastro); e as **regras de segurança** bloqueiam leitura e escrita de usuários desativados.
- **Criar usuário pelo gerente:** o app usa uma **segunda instância do Firebase** para criar a conta sem derrubar a sessão do gerente.
- **Primeiro povoamento:** as regras liberam a gravação inicial **somente enquanto `config/regrasAlerta` não existir**. Depois disso, valem as permissões por perfil.

> Diferença em relação ao prompt: o Firestore não permite que a regra de segurança consulte "as entregas do motorista" ao ler um armazém. Por isso, **qualquer usuário ativo pode ler os armazéns** (dados não sensíveis), e o app mostra ao motorista apenas o armazém de destino das entregas dele.

---

## 3. Push real com o relay no Cloudflare (grátis, sem cartão)

O envio de push exige uma credencial de servidor, que não pode ficar dentro do APK. O relay guarda essa credencial e envia o push pela FCM HTTP v1 API.

1. **Chave da conta de serviço:** no console do Firebase → ⚙️ **Configurações do projeto → Contas de serviço → Gerar nova chave privada**. Isso baixa um JSON. **Guarde com cuidado e nunca o coloque no Git.**
2. Crie uma conta grátis em <https://dash.cloudflare.com/sign-up>.
3. No terminal, dentro de `push-relay/`:
   ```bash
   npm install
   npx wrangler login
   ```
4. Edite `push-relay/wrangler.toml` e troque `FIREBASE_PROJECT_ID` pelo ID do seu projeto.
5. Cadastre a chave como **secret** (cole o JSON inteiro quando pedir):
   ```bash
   npx wrangler secret put FIREBASE_SERVICE_ACCOUNT
   ```
6. Publique:
   ```bash
   npx wrangler deploy
   ```
   O comando mostra a URL, por exemplo `https://logrota-push-relay.SEU-USUARIO.workers.dev`.
7. Coloque a URL no `local.properties` da raiz do projeto Android:
   ```properties
   PUSH_RELAY_URL=https://logrota-push-relay.SEU-USUARIO.workers.dev
   ```
8. Gere o APK de novo.

**Como funciona:** quando um motorista conclui uma entrega e o armazém **passa** para o nível crítico, o app grava o alerta no Firestore (na mesma transação) e chama o relay. O relay valida o login do usuário, confere o alerta no banco e envia o push para os tópicos `alertas-supervisor` e `alertas-gerente`, respeitando as chaves da tela "Regras de alerta". Tocar na notificação abre a central de alertas. Se o relay estiver fora do ar, o alerta continua na central e aparece como banner para quem estiver com o app aberto.

---

## 4. Gerar o APK de debug

**No Android Studio** (Ladybug ou mais novo): abra a pasta do projeto → **Build → Build App Bundle(s)/APK(s) → Build APK(s)**.

**Pelo terminal** (JDK 17 ou mais novo):
```bash
./gradlew assembleDebug
```

O arquivo sai em `app/build/outputs/apk/debug/app-debug.apk`.

**Instalar no celular (Android 7 ou mais novo):** copie o APK para o celular (cabo, Google Drive ou WhatsApp) → abra o arquivo → permita **"Instalar apps desconhecidos"** para o app usado → Instalar. No Android 13 ou mais novo, aceite a permissão de **notificações** ao abrir o app.

---

## 5. Testes automáticos

```bash
./gradlew :app:testDebugUnitTest                 # regras de negócio (7 testes)
./gradlew :app:testDebugUnitTest -Ptelas=true    # + percorre os 3 perfis e salva capturas em 5 tamanhos de tela
cd push-relay && npm test                        # validação de token e assinatura do relay (3 testes)
cd firestore-tests && npm install && npm test    # regras de segurança no emulador do Firestore (7 testes)
```

As capturas vão para `app/build/outputs/telas/<tamanho>/`: `320x640`, `360x640_fonte115`, `360x800`, `411x891_fonte130` e `tablet800`.

---

## 6. Estrutura

```
app/src/main/java/com/logrota/app/
  MainActivity.kt          splash, edge-to-edge, WindowSizeClass, permissão de notificação
  LogRotaApp.kt           Application + AppContainer (Firebase x Modo demonstração)
  MainViewModel.kt         estado da sessão, dados em tempo real, ações
  data/                    modelos, LogRotaRepository, FirestoreRepository, FakeRepository, SeedData, mapeadores
  data/push/               LogRotaMessagingService, PushRelayClient, TopicManager, notificações
  domain/Rules.kt          OccupancyRules, StatusRules, AlertEngine, PlacaRules
  ui/theme/                cores, tipografia (Inter), tema
  ui/components/           AppHeader, BottomNavBar, chips, barras, botões, estados, banner de push
  ui/navigation/           NavGraph com guarda de rotas por perfil
  ui/screens/              login, motorista, supervisor (incl. mapa), gerente, demo
firestore.rules / firestore.indexes.json / firebase.json
push-relay/                Cloudflare Worker (worker.js, wrangler.toml, testes)
firestore-tests/           testes das regras no emulador
CHECKLIST_TESTES.md        roteiro de testes manuais nos 4 celulares
```
