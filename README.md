# ADB 5555 Enabler

Projeto Android nativo Kotlin + Jetpack Compose. Android 11+ (API 30), sem root.

## Compilar
Abra esta pasta no Android Studio, configure JDK 17 e SDK 36, aguarde o Gradle Sync e execute app. Pelo terminal: gradlew.bat assembleDebug (Windows) ou ./gradlew assembleDebug (Linux/macOS).

O APK será gerado em app/build/outputs/apk/debug/app-debug.apk. Dependências Maven/JitPack exigem internet.

## Uso
Ative Depuração sem fio. Em tela dividida, abra o diálogo de código de pareamento do Android, informe sua porta e código no app e toque Parear. Depois copie a porta da tela principal de Depuração sem fio para Porta de conexão sem fio e toque Ativar. Se 127.0.0.1 for recusado, use o IP local exibido pelo próprio Android.

O app usa uma identidade RSA persistente no armazenamento privado sem backup, pareamento TLS/SPAKE2 da libadb, serviço ADB tcpip:5555 e verificação autenticada da porta resultante. Não depende de binário adb, ProcessBuilder, root ou setprop sem privilégios. As portas de pareamento e conexão são distintas. Não garante reativação após reiniciar ou em fabricantes que bloqueiam esse serviço.

UI em ui/ e MainActivity; estado no AdbViewModel; comunicação e identidade em data/. Tema em ui/theme/. Os logs não guardam o código de pareamento.

Biblioteca: https://github.com/MuntashirAkon/libadb-android (3.1.1), Conscrypt 2.5.3 e Bouncy Castle 1.81.

## Versão publicada

Versão atual: **1.0.1** (versionCode 2), com ícone adaptativo e suporte a ícones temáticos.

[Baixar APK e código-fonte](https://github.com/MarkMartinns/ADB5555Enabler/releases/tag/v1.0.1)

O APK disponibilizado usa a assinatura de desenvolvimento do projeto. A compilação assembleDebug foi concluída e esta versão foi instalada no Galaxy A72 por USB. A sessão ADB pela VPN WireGuard respondeu após o teste do usuário.

SHA256 do APK: DB7B9240111BC14E34DF9FEE78A2D9D6CF1A9BA4C68EF0AB8E5635B8AC83D34B
