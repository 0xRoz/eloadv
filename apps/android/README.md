# EloADV para Android

Aplicativo nativo em Kotlin, Jetpack Compose e Material 3 para o advogado cadastrar números de atendimento, convidar clientes e responder a pedidos de confirmação. O tema claro e escuro segue a identidade do EloADV, com o escudo e a paleta azul da [interface web no repositório](../web/).

![Números de atendimento no aplicativo Android](../../docs/images/android/canais-claro.webp)

O aplicativo roda com um repositório local e dados fictícios. O cadastro exemplifica a confirmação do canal e mantém a identidade do advogado pendente de validação. O convite usa um QR de uso único e exige aprovação. Em caso de perda ou roubo, o advogado pode suspender todos os números do cenário.

## Build e testes

O projeto usa o Android SDK 36. A partir de `apps/android`, o Gradle Wrapper compila o APK de teste e executa as verificações locais.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Os testes de navegação usam um emulador Android.

```sh
./gradlew :app:connectedDebugAndroidTest
```

A suíte cobre cadastro com identidade pendente, convite e aceite, autorização pelo advogado, confirmação de um número temporário, divergência, recusa, indisponibilidade e suspensão. O [circuito e o verificador Soroban](../../zk/) têm sua própria validação na testnet da Stellar.
