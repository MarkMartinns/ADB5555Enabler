<div align="center">

<img src="docs/assets/hero-banner.png" alt="ADB 5555 Enabler v2.1.0 — Auto Wireless ADB sem Root" width="100%" />

<br />
<br />

<a href="https://github.com/MarkMartinns/ADB5555Enabler/releases/tag/v2.1.0">
  <img src="https://img.shields.io/badge/Release-v2.1.0-2EE59D?style=for-the-badge&logo=github&logoColor=061014" alt="Versão v2.1.0" />
</a>
<img src="https://img.shields.io/badge/Android-11%2B%20(API%2030--36)-3DDC84?style=for-the-badge&logo=android&logoColor=061014" alt="Android 11+" />
<img src="https://img.shields.io/badge/Kotlin-2.2.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.2.21" />
<img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-38E8FF?style=for-the-badge&logo=jetpackcompose&logoColor=061014" alt="Jetpack Compose Material 3" />
<img src="https://img.shields.io/badge/Root-N%C3%A3o%20Necess%C3%A1rio-FFB84D?style=for-the-badge&logo=androidauto&logoColor=061014" alt="Sem Root" />
<img src="https://img.shields.io/badge/Protocolo-TLS%20%2F%20SPAKE2%20%2B%20mDNS-FF5C72?style=for-the-badge&logo=wireguard&logoColor=white" alt="TLS SPAKE2 mDNS" />

<br />

<a href="https://github.com/MarkMartinns/ADB5555Enabler/stargazers">
  <img src="https://img.shields.io/github/stars/MarkMartinns/ADB5555Enabler?style=flat-square&color=FFB84D&labelColor=141821" alt="GitHub Stars" />
</a>
<a href="https://github.com/MarkMartinns/ADB5555Enabler/releases">
  <img src="https://img.shields.io/github/downloads/MarkMartinns/ADB5555Enabler/total?style=flat-square&color=2EE59D&labelColor=141821" alt="Downloads" />
</a>
<a href="https://github.com/MarkMartinns/ADB5555Enabler/commits/main">
  <img src="https://img.shields.io/github/last-commit/MarkMartinns/ADB5555Enabler?style=flat-square&color=38E8FF&labelColor=141821" alt="Último Commit" />
</a>
<img src="https://img.shields.io/badge/Tamanho%20APK-71.1%20MB-8B5CF6?style=flat-square&labelColor=141821" alt="Tamanho APK" />

<br />
<br />

### ⚡ Ative a porta ADB TCP/IP `:5555` automaticamente no Android 11+ — sem root, sem cabo USB e sem tela dividida!

[⬇️ **Baixar APK v2.1.0 (Download Direto)**](https://github.com/MarkMartinns/ADB5555Enabler/releases/download/v2.1.0/ADB5555Enabler-v2.1.0.apk) ·
[✨ **Novidades**](#-novidades-da-v210) ·
[📱 **Interface**](#-interface-do-aplicativo) ·
[🚀 **Como Usar**](#-como-usar) ·
[🧩 **Arquitetura**](#-arquitetura--stack-técnica) ·
[🔐 **Segurança**](#-segurança-privacidade--permissões) ·
[🛠️ **Compilar**](#-compilando-do-código-fonte) ·
[❓ **FAQ**](#-perguntas-frequentes-faq)

<br />

<img src="docs/assets/neon-divider.svg" alt="divider" width="100%" />

</div>

## 🌟 Por que usar o ADB 5555 Enabler?

No **Android 11 ou superior**, a **Depuração sem fio** nativamente altera a porta aleatória toda vez que o Wi-Fi ou o modo de depuração é religado. Isso quebra atalhos fixos no computador, scripts de automação, espelhamento com **scrcpy** e conexões remotas via **VPN (WireGuard, Tailscale, IPSec)**.

O **ADB 5555 Enabler** resolve isso direto no celular, de forma **100% nativa e sem root**:
- 📡 **Descobre automaticamente** a porta TLS dinâmica do Android via **mDNS (`NsdManager`)**;
- 🔐 **Autentica localmente** usando sua identidade **RSA-2048** pareada via **TLS/SPAKE2**;
- 🚀 **Envia `tcpip:5555` e valida** que a porta `5555` realmente respondeu e autenticou;
- 🔔 **Pareia pela notificação** usando `RemoteInput` — chega de fazer malabarismo com tela dividida!
- 🌐 **Reconhece sua VPN e LAN** e entrega o comando `adb connect <IP>:5555` pronto para copiar com 1 toque.

> [!TIP]
> **Perfeito para uso com VPN (WireGuard / Tailscale / IPSec) e `scrcpy`!**  
> O app detecta automaticamente interfaces `wg*`, `tun*`, `ipsec*` e sub-redes `10.10.10.x`, priorizando o IP da VPN no botão de cópia rápida para conectar o notebook ao celular de qualquer lugar.

<br />

<img src="docs/assets/neon-divider.svg" alt="divider" width="100%" />

## ✨ Novidades da v2.1.0

A versão **2.1.0** (`versionCode 4`) é uma evolução completa em relação à `1.0.1`, transformando o app de um utilitário manual em uma central **automática, moderna e inteligente** de ADB sem fio:

| Recurso | v1.0.1 (Anterior) | 🚀 v2.1.0 (Atual) |
| :--- | :--- | :--- |
| 🔔 **Pareamento inicial** | Manual em tela dividida | **Notificação interativa (`RemoteInput`)** sem tela dividida + modo manual opcional |
| 📡 **Descoberta da porta ADB Wi-Fi** | Digitação manual a cada conexão | **Auto-detecção em tempo real via mDNS** (`_adb-tls-connect._tcp.` e `_adb-tls-pairing._tcp.`) |
| ⚡ **Ativação da porta 5555** | Acionamento manual | **Auto-ativação instantânea** ao ligar a Depuração sem fio |
| 🛰️ **Execução em 2º plano** | Apenas com o app aberto | **Serviço leve (`AdbAutoEnableService`)** monitorando `adb_wifi_enabled` + mDNS |
| 🌐 **Detecção de IP & VPN** | IP informado manualmente | **Detecta LAN + VPN (`wg`, `tun`, `ipsec`)** e copia `adb connect IP:5555` em 1 toque |
| 🎨 **Interface & Feedback** | Layout inicial simples | **Dashboard Material 3 Dark Neon**, animações `spring`, status pulsante, háptico e Console ao vivo |
| 🔌 **Fallback inteligente** | Conexão direta simples | Tenta porta detectada/manual, `127.0.0.1` + IP LAN e fallback automático `connectTls` / `autoConnect` |

<br />

<img src="docs/assets/neon-divider.svg" alt="divider" width="100%" />

## 📱 Interface do Aplicativo

<div align="center">
  <img src="docs/assets/app-showcase.png" alt="Interface real do ADB 5555 Enabler v2.1.0 — Material 3 Dark Neon" width="100%" />
</div>

<br />

- 🟢 **Cartão de Status Dinâmico**: muda de cor automaticamente conforme o estado — **Verde Esmeralda** (`#2EE59D`) quando a porta `5555` está ativa, **Ciano Elétrico** (`#38E8FF`) quando detecta ADB Wi-Fi, **Âmbar** (`#FFB84D`) em operação e **Coral** (`#FF5C72`) quando fechada.
- 🏷️ **Status Pills ao vivo**: acompanhe em um olhar `5555 ABERTA / FECHADA`, a porta TLS detectada (`ADB Wi-Fi :porta`) e o endereço da **VPN** ativa.
- 📋 **Comando copiável em 1 toque**: toque em `adb connect <IP>:5555` para copiar direto para a área de transferência.
- ⚙️ **Atalho rápido**: botão direto para abrir as **Opções do Desenvolvedor** sem navegar por menus.
- 🖥️ **Console integrado retrátil**: mostra timestamps em tempo real de cada etapa (descoberta mDNS, autenticação, resposta do `tcpip:5555` e validação) — mantendo o código de pareamento fora dos logs.

<br />

<img src="docs/assets/neon-divider.svg" alt="divider" width="100%" />

## 🚀 Como Usar

<div align="center">
  <img src="docs/assets/workflow-infographic.png" alt="Fluxo Automático em 3 Passos do ADB 5555 Enabler" width="100%" />
</div>

### 📋 Pré-requisitos
- Smartphone ou tablet com **Android 11 ou superior (API 30+)**;
- **Opções do Desenvolvedor** ativadas no Android (*Configurações → Sobre o telefone → toque 7 vezes em Número da compilação*);
- Conexão **Wi-Fi ativa** (exigência nativa do Android para ligar a *Depuração sem fio*).

---

### 1️⃣ Primeira vez — Pareamento Rápido via Notificação (sem tela dividida!)

1. Abra o **ADB 5555 Enabler** e expanda o cartão **Pareamento**.
2. Toque em **`Parear via Notificação (sem tela dividida)`** — o app dispara uma notificação interativa e abre automaticamente as *Opções do Desenvolvedor*.
3. Entre em **Depuração sem fio**, ligue a chave e toque em **Parear dispositivo com código de pareamento**.
4. Puxe a barra de notificações, toque em **`Inserir código`** na notificação do ADB 5555 Enabler, digite os **6 dígitos** e envie!
5. O `PairingReplyReceiver` detecta a porta de pareamento via mDNS, realiza o pareamento **TLS/SPAKE2** e autoriza a identidade RSA persistente do app.

> [!NOTE]
> Prefere o método tradicional? Você também pode usar **tela dividida** e digitar a **Porta** (preenchida automaticamente quando detectada via mDNS) e o **Código de 6 dígitos** diretamente dentro do cartão **Pareamento**.

---

### 2️⃣ Uso Diário — 100% Automático

Depois de parear **uma única vez**:
- Basta ligar a **Depuração sem fio** (inclusive pelo bloco rápido na barra de status do Android!).
- Com **`Auto-ativar ao ligar ADB Wi-Fi`** ligado, o app detecta a porta TLS via mDNS e libera a porta `:5555` sozinho.
- Quer que funcione **mesmo com o app fechado**? Ative **`Monitorar em segundo plano`** para iniciar o serviço leve `AdbAutoEnableService`.

---

### 3️⃣ Conectando pelo PC / Notebook (LAN ou VPN)

Com a porta **5555 ativa**, toque na barra de comando no app para copiar e execute no seu computador:

```bash
# Exemplo via VPN (WireGuard / Tailscale) ou rede Wi-Fi local (LAN)
adb connect 10.10.10.2:5555

# Verifique o dispositivo conectado
adb devices
```

> [!IMPORTANT]
> **Portas diferentes no Android:** a *porta de pareamento* (temporária do diálogo de 6 dígitos), a *porta de conexão TLS* (exibida na tela de Depuração sem fio) e a *porta final `5555`* são distintas. O ADB 5555 Enabler descobre e orquestra automaticamente as duas primeiras para ativar e validar a `:5555`.

<br />

<img src="docs/assets/neon-divider.svg" alt="divider" width="100%" />

## 🧩 Arquitetura & Stack Técnica

<div align="center">
  <img src="docs/assets/architecture-stack.png" alt="Arquitetura e Pilares Técnicos do ADB 5555 Enabler" width="100%" />
</div>

<br />

### 🔄 Fluxo Interno de Componentes

```mermaid
flowchart LR
    UI["🎨 MainActivity<br/>Jetpack Compose · M3"] --> VM["🧠 AdbViewModel<br/>StateFlow + Coroutines"]
    BG["🛰️ AdbAutoEnableService<br/>ForegroundService + ContentObserver"] --> MDNS["📡 AdbMdnsDiscovery<br/>NsdManager (mDNS)"]
    NOTIF["🔔 PairingReplyReceiver<br/>RemoteInput (6 dígitos)"] --> REPO
    VM --> MDNS
    VM --> REPO["⚙️ AdbRepository<br/>Validação IP · tcpip:5555"]
    BG --> REPO
    REPO --> ID["🔐 AdbIdentity<br/>RSA-2048 · X.509 sem backup"]
    ID --> LIB["⚡ libadb-android 3.1.1<br/>Conscrypt TLS + Bouncy Castle"]
    LIB --> ADBD(("📱 Android adbd<br/>Porta TCP :5555"))

    style UI fill:#141821,stroke:#38E8FF,stroke-width:2px,color:#F3F6FC
    style VM fill:#141821,stroke:#38E8FF,stroke-width:2px,color:#F3F6FC
    style BG fill:#141821,stroke:#2EE59D,stroke-width:2px,color:#F3F6FC
    style MDNS fill:#141821,stroke:#2EE59D,stroke-width:2px,color:#F3F6FC
    style NOTIF fill:#141821,stroke:#FFB84D,stroke-width:2px,color:#F3F6FC
    style REPO fill:#141821,stroke:#8B5CF6,stroke-width:2px,color:#F3F6FC
    style ID fill:#141821,stroke:#A78BFA,stroke-width:2px,color:#F3F6FC
    style LIB fill:#141821,stroke:#FF5C72,stroke-width:2px,color:#F3F6FC
    style ADBD fill:#153638,stroke:#2EE59D,stroke-width:2.5px,color:#2EE59D
```

### 📂 Estrutura do Projeto

```text
ADB5555Enabler/
├── app/src/main/
│   ├── AndroidManifest.xml                              # Permissões, MainActivity, FGS specialUse e Receiver
│   ├── java/com/mark/adbenabler/
│   │   ├── MainActivity.kt                              # Dashboard Material 3 Dark Neon + animações e controles
│   │   ├── ui/
│   │   │   ├── AdbViewModel.kt                          # Estado reativo (StateFlow), polling 2s e auto-ativação
│   │   │   └── theme/                                   # Paleta neon (Color.kt), Shapes (Shape.kt) e Theme.kt
│   │   ├── data/
│   │   │   ├── AdbIdentity.kt                           # Geração e persistência RSA-2048 + X.509 sem backup
│   │   │   ├── AdbMdnsDiscovery.kt                      # Descoberta mDNS (_adb-tls-connect e _adb-tls-pairing)
│   │   │   └── AdbRepository.kt                         # Pareamento SPAKE2, tcpip:5555, validação e detecção LAN/VPN
│   │   └── service/
│   │       ├── AdbAutoEnableService.kt                  # Serviço em 2º plano + ContentObserver + notificações
│   │       └── PairingReplyReceiver.kt                  # BroadcastReceiver para resposta rápida (RemoteInput)
│   └── res/                                             # Ícone adaptativo vetorial e suporte a ícone temático (Android 13+)
└── docs/assets/                                         # Banners, mockups e infográficos da documentação
```

### 🛠️ Stack & Dependências

| Camada | Tecnologia / Biblioteca | Versão | Função |
| :--- | :--- | :---: | :--- |
| 🏗️ **Build & Linguagem** | Kotlin + Android Gradle Plugin + JDK 17 | `2.2.21` / `8.13.2` | Compilação nativa moderna (`compileSdk 36`, `minSdk 30`) |
| 🎨 **Interface** | Jetpack Compose BOM + Material 3 + Icons Extended | `2025.10.01` | UI declarativa Edge-to-Edge com animações fluidas |
| 🔄 **Estado & Assincronia** | Lifecycle ViewModel Compose + Kotlinx Coroutines | `2.9.4` / `1.10.2` | Fluxos reativos (`StateFlow`) e operações de rede fora da UI |
| 🔌 **Protocolo ADB** | [MuntashirAkon/libadb-android](https://github.com/MuntashirAkon/libadb-android) | `3.1.1` | Cliente ADB nativo (TLS/SPAKE2, `connectTls`, `autoConnect`, streams) |
| 🔐 **TLS & Criptografia** | Conscrypt + Bouncy Castle (`bcpkix-jdk15to18`) | `2.5.3` / `1.81` | Handshake TLS compatível com Android 11+ e geração X.509/RSA-2048 |

<br />

<img src="docs/assets/neon-divider.svg" alt="divider" width="100%" />

## 🔐 Segurança, Privacidade & Permissões

- **Identidade privada local**: gera um par **RSA-2048** e certificado **X.509** próprio (`CN=ADB 5555 Enabler`) salvo exclusivamente em `noBackupFilesDir/adb-identity`, com `android:allowBackup="false"`.
- **Zero root e zero binários externos**: não executa `su`, `setprop`, `ProcessBuilder` nem binário `adb` empacotado.
- **Filtro estrito de host local**: tanto o `AdbMdnsDiscovery` quanto o `AdbRepository` validam que o endereço alvo pertença estritamente a `127.0.0.1` ou a uma interface IPv4 do próprio aparelho.
- **Privacidade de logs**: o console interno **nunca** armazena ou exibe o código de pareamento de 6 dígitos.

### 🛡️ Permissões Solicitadas (Transparência Total)

| Permissão | Por que o app precisa dela? |
| :--- | :--- |
| `INTERNET` | Conectar localmente (`127.0.0.1` / IP local) ao daemon ADB do próprio aparelho e realizar descoberta mDNS. |
| `ACCESS_NETWORK_STATE` | Identificar o IP local (`wlan`) e o IP da VPN ativa (`wg`, `tun`, `ipsec`) para exibir o comando pronto. |
| `FOREGROUND_SERVICE` | Manter o monitoramento ativo em segundo plano quando o usuário ativa a chave opcional no app. |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Tipo de serviço em primeiro plano exigido no Android 14+ para monitorar mDNS da Depuração sem fio. |
| `POST_NOTIFICATIONS` | Exibir a notificação de pareamento rápido (`RemoteInput`) e o status discreto do serviço em segundo plano (Android 13+). |

> [!WARNING]
> **Boas práticas de segurança em redes públicas:**  
> Enquanto a porta TCP `5555` estiver aberta, qualquer dispositivo na mesma rede pode tentar uma conexão ADB (embora o Android ainda exija autorização da chave RSA do computador na tela do celular). Em redes Wi-Fi públicas ou compartilhadas, desative a Depuração sem fio quando não estiver usando ou prefira conectar através de uma **VPN privada (ex.: WireGuard)**.

<br />

<img src="docs/assets/neon-divider.svg" alt="divider" width="100%" />

## 📦 Download & Verificação (`v2.1.0`)

<div align="center">

[![Baixar APK v2.1.0](https://img.shields.io/badge/BAIXAR%20APK-ADB5555Enabler--v2.1.0.apk-2EE59D?style=for-the-badge&logo=android&logoColor=061014)](https://github.com/MarkMartinns/ADB5555Enabler/releases/download/v2.1.0/ADB5555Enabler-v2.1.0.apk)
[![Notas da Release v2.1.0](https://img.shields.io/badge/VER%20RELEASE-v2.1.0%20no%20GitHub-38E8FF?style=for-the-badge&logo=github&logoColor=061014)](https://github.com/MarkMartinns/ADB5555Enabler/releases/tag/v2.1.0)

</div>

| Campo | Detalhe |
| :--- | :--- |
| **Versão** | `2.1.0` (`versionCode = 4`) |
| **Application ID** | `com.mark.adbenabler` |
| **Compatibilidade** | Android 11+ (API 30 até API 36) |
| **Arquivo APK** | `ADB5555Enabler-v2.1.0.apk` (assinatura de desenvolvimento do projeto) |
| **SHA-256** | `ABE83351E47673C149980E88ECC77E7A34F9411852E06B102D389F93918939A6` |

Para verificar a integridade do APK baixado:

```powershell
# Windows (PowerShell)
Get-FileHash .\ADB5555Enabler-v2.1.0.apk -Algorithm SHA256
```

```bash
# Linux / macOS
sha256sum ADB5555Enabler-v2.1.0.apk
```

<br />

<img src="docs/assets/neon-divider.svg" alt="divider" width="100%" />

## 🛠️ Compilando do Código-Fonte

### Via Android Studio
1. Clone o repositório e abra a pasta raiz no **Android Studio**:
   ```bash
   git clone https://github.com/MarkMartinns/ADB5555Enabler.git
   ```
2. Configure **JDK 17** e **Android SDK 36**.
3. Aguarde o **Gradle Sync** (requer acesso à internet para baixar dependências do Google Maven, Maven Central e JitPack).
4. Execute o módulo `:app` no seu aparelho.

### Via Terminal (CLI)

```powershell
# Windows
.\gradlew.bat assembleDebug
```

```bash
# Linux / macOS
./gradlew assembleDebug
```

O APK compilado será gerado em: `app/build/outputs/apk/debug/app-debug.apk`.

<br />

<img src="docs/assets/neon-divider.svg" alt="divider" width="100%" />

## ❓ Perguntas Frequentes (FAQ)

<details>
<summary><strong>🔄 A porta 5555 continua aberta após reiniciar o celular?</strong></summary>
<br />
Não — por padrão de segurança do próprio Android, reiniciar o aparelho desativa o modo <code>tcpip:5555</code> e a Depuração sem fio. Porém, como o pareamento RSA fica salvo, basta ligar novamente a Depuração sem fio e o <strong>ADB 5555 Enabler</strong> reabre a porta <code>5555</code> automaticamente em segundos!
</details>

<details>
<summary><strong>📡 O mDNS não detectou a porta automaticamente. O que fazer?</strong></summary>
<br />
Alguns roteadores ou ROMs podem atrasar a resolução mDNS local. Você pode abrir a seção <strong>Avançado (Porta/IP manual)</strong> no app, informar a porta exibida na tela de <em>Depuração sem fio</em> (e opcionalmente o IP local do aparelho em vez de <code>127.0.0.1</code>) e tocar em <strong>Abrir Porta 5555</strong>.
</details>

<details>
<summary><strong>🚫 Recebi erro de conexão recusada em <code>127.0.0.1</code></strong></summary>
<br />
Na versão 2.1.0, o app já tenta automaticamente <code>127.0.0.1</code> e o IP da sua rede Wi-Fi (<code>wlan</code>) como fallback. Se ainda falhar, confirme que o pareamento já foi concluído e informe explicitamente o IP local exibido pelo Android na seção <strong>Avançado</strong>.
</details>

<details>
<summary><strong>🔋 O serviço em segundo plano foi encerrado pelo sistema</strong></summary>
<br />
Em fabricantes com gerenciamento agressivo de bateria (Samsung One UI, Xiaomi HyperOS/MIUI, Motorola, etc.), configure o app <strong>ADB 5555 Enabler</strong> como <em>Sem restrições</em> nas configurações de bateria do Android para manter o <code>AdbAutoEnableService</code> sempre pronto.
</details>

<details>
<summary><strong>🌐 Funciona com WireGuard, Tailscale e <code>scrcpy</code>?</strong></summary>
<br />
Sim! Uma vez que a porta <code>5555</code> está aberta e autenticada, qualquer ferramenta ADB (<code>adb shell</code>, <code>scrcpy</code>, Android Studio, scripts automatizados) funciona normalmente tanto pela rede local quanto por túneis VPN como WireGuard e Tailscale.
</details>

<br />

<img src="docs/assets/neon-divider.svg" alt="divider" width="100%" />

## 📋 Histórico de Versões

- **🚀 `v2.1.0` (`versionCode 4`)**
  - Novo Dashboard **Material 3 Dark Neon** com indicadores pulsantes, pills dinâmicas e feedback háptico;
  - **Descoberta automática via mDNS** (`AdbMdnsDiscovery`) para portas de conexão e pareamento;
  - **Pareamento rápido via Notificação (`RemoteInput`)** sem precisar de tela dividida (`PairingReplyReceiver`);
  - **Serviço de monitoramento em segundo plano** (`AdbAutoEnableService`) com `ContentObserver` em `adb_wifi_enabled`;
  - Detecção automática de **IP de VPN** (`wg`, `tun`, `ipsec`, `10.10.10.x`) + botão de cópia de `adb connect <IP>:5555`;
  - Fallback inteligente de conexão (`connectTls` / `autoConnect`) e console de diagnóstico integrado.
- **📦 `v1.0.1` (`versionCode 2`)**
  - Versão inicial funcional em Kotlin + Jetpack Compose com identidade RSA-2048, pareamento TLS/SPAKE2, ativação manual de `tcpip:5555`, ícone adaptativo e suporte a ícones temáticos (testada no Galaxy A72 via WireGuard).

<br />

<div align="center">

<img src="docs/assets/neon-divider.svg" alt="divider" width="100%" />

<br />
<br />

<img src="docs/assets/app-icon.svg" alt="Ícone ADB 5555 Enabler" width="64" height="64" />

<br />

**ADB 5555 Enabler** — Desenvolvido com 💙 **Kotlin** & **Jetpack Compose** por [**@MarkMartinns**](https://github.com/MarkMartinns)  
<sub>Powered by <a href="https://github.com/MuntashirAkon/libadb-android">libadb-android</a> · <a href="https://github.com/google/conscrypt">Conscrypt</a> · <a href="https://www.bouncycastle.org/">Bouncy Castle</a></sub>

</div>

---

## Créditos e licença

Criado por **Marcos Martins** ([@MarkMartinns](https://github.com/MarkMartinns)) — projeto original: https://github.com/MarkMartinns/ADB5555Enabler

Licenciado sob a [Marcos Martins Attribution License](LICENSE): qualquer um pode usar, modificar, distribuir e vender, mas os créditos ao autor original são obrigatórios e nunca podem ser removidos. Ao publicar ou distribuir este app (loja, site, GitHub, redes sociais), é obrigatório dar crédito visível a Marcos Martins (@MarkMartinns) com link para o projeto original, e nunca apresentar o app como criação própria.
