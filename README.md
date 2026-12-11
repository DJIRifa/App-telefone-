# Ligar Rápido

App Android pessoal para ligar e mandar mensagens com **gestos de deslizar**, ao estilo One UI mas com
design e ícones próprios. Não substitui a app de telefone: as chamadas são feitas com `ACTION_CALL` e o
ecrã da chamada continua a ser o do Telefone do sistema.

- **Deslizar para a direita → ligar** (fundo verde). **Para a esquerda → mensagem** (fundo azul).
  Dispara a partir de ~100 dp ou com um gesto rápido; vibra ao passar o limite e a linha volta sempre ao sítio.
- **Tocar** numa linha abre Ligar / Mensagem / Detalhes. **Toque longo**: copiar número, adicionar aos
  contactos, ver no Telefone.
- Separadores **Teclado**, **Recentes** (abre aqui) e **Contactos**, com o cabeçalho grande que encolhe ao fazer scroll.
- Sem permissão de Internet, sem analytics.

Design de referência: <https://claude.ai/artifact/Kjr46dyjNDMS6H6akNVa2g>

## Compilar e instalar (Windows)

1. Clonar para `C:\Users\joaor\AndroidStudioProjects\LigarRapido`:
   ```
   git clone https://github.com/DJIRifa/App-telefone- C:\Users\joaor\AndroidStudioProjects\LigarRapido
   ```
2. Ligar o telemóvel por USB com a depuração USB ativa.
3. Fazer duplo clique em `compilar.bat`. Compila, copia o APK para `Transferências/LigarRapido.apk`
   e no fim diz para o instalar pelo gestor de ficheiros (no Xiaomi o `adb install` dá
   `INSTALL_FAILED_USER_RESTRICTED`).

O `compilar.bat` usa o JDK do Android Studio (`C:\Program Files\Android\Android Studio1\jbr`) e o SDK em
`%LOCALAPPDATA%\Android\Sdk`. Também abre normalmente no Android Studio.

## Projeto

| | |
|---|---|
| Pacote | `pt.joao.ligarrapido` |
| Linguagem | Kotlin + Jetpack Compose (Material 3), um só módulo `app` |
| SDK | compileSdk 36, targetSdk 36, minSdk 30 |
| Gradle | AGP 8.13.0, Gradle 8.13, Kotlin 2.3.21 |
| Bibliotecas | AndroidX Core, Activity Compose, Lifecycle, Compose (BOM 2026.06.01), DataStore |

As versões das bibliotecas são as mais recentes que ainda funcionam com AGP 8.13 / compileSdk 36
(as seguintes já exigem AGP 9 e compileSdk 37).

```
app/src/main/java/pt/joao/ligarrapido/
├── MainActivity.kt              separadores, permissões, tema
├── AppViewModel.kt              dados (CallLog, Contactos) com ContentObserver, definições
├── data/                        modelos, leitura do registo e dos contactos, números, DataStore
└── ui/
    ├── Acoes.kt                 ligar / mensagem / detalhes / escolher número / escolher SIM
    ├── Icones.kt                ícones próprios (vetores)
    ├── componentes/             LinhaDeslizante (gestos), CabecalhoGrande, Avatar, barra, ...
    ├── recentes/ contactos/ teclado/ definicoes/ permissoes/
    └── tema/                    cores (escuro e claro) e letra Inter
```

## Permissões

| Permissão | Para quê | Sem ela |
|---|---|---|
| `READ_CALL_LOG` | Recentes | Recentes mostra um aviso com atalho |
| `READ_CONTACTS` | nomes, fotos, favoritos, sugestões do teclado | Contactos mostra um aviso; Recentes usa os nomes em cache |
| `CALL_PHONE` | ligar logo com o gesto | usa `ACTION_DIAL` (abre o Telefone com o número escrito) |
| `VIBRATE` | vibração dos gestos e do teclado | — |
| `READ_PHONE_STATE` | só para "Perguntar sempre o SIM" (lista os SIM) | pedida apenas quando ativas essa opção |

## Definições (menu ⋮)

Trocar a direção dos gestos · Vibração nos gestos · Perguntar sempre o SIM · Tema (escuro / claro / sistema) ·
Mostrar outra vez a dica dos gestos.

## Licenças

A letra [Inter](https://github.com/rsms/inter) está incluída em `app/src/main/res/font` (SIL Open Font License,
ver `licencas/Inter-OFL.txt`).
