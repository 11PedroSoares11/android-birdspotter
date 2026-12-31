# BirdSpotter (Android)

Aplicação Android em Kotlin para registo, organização e partilha social de observações de aves, com persistência local, sincronização na cloud, dados meteorológicos do IPMA, localização GPS, mapas e suporte a NFC (HCE).

## Funcionalidades principais

* **Autenticação e perfil:** boas-vindas, registo, login, recuperação de palavra-passe, edição de perfil, estatísticas, mapa de avistamentos próprios (`MySightsMapScreen`), seleção de tema e idioma (Português e Inglês).
* **Início e meteorologia:** ecrã inicial com secção meteorológica alimentada pela API do IPMA (via Retrofit).
* **Observações e sensores:** registo de observações com mapa (`ObservationMap`), helper de GPS, sensor de estabilidade de câmara e deteção de movimento.
* **Coleção:** consulta de espécies e ecrã de detalhes de cada ave.
* **Social:** feed de publicações, partilha de contacto, amigos, grupos, rankings e interação por NFC (`SocialNfc` / HCE).
* **Sincronização e notificações:** workers em segundo plano com WorkManager (`SyncObservationsWorker`, `DailyRainWorker`) e notificações locais (`NotificationHelper`).
* **Interface adaptativa:** suporte a diferentes tamanhos de ecrã, incluindo navegação lateral para tablet (`TabletNavigationSidebar`).

## Arquitetura e organização

O projeto está estruturado em camadas dentro de `app/src/main/java/com/example/cmu_8230289_8230178/`:

* `data/` — persistência local (`AppDatabase`, DAOs, entidades e `UserPreferences`), fontes remotas (`FirebaseAuthSource`, `FirestoreSource`, cliente Retrofit IPMA) e repositórios.
* `domain/model/` — modelos de domínio (`BirdSpecies`, `Groups`, `Observation`, `User`).
* `presentation/` — ecrãs, eventos, estados de UI e ViewModels organizados por funcionalidade (`auth`, `home`, `observation`, `collection`, `social`, `profile`).
* `navigation/` e `ui/` — rotas, transições, tema e layout adaptativo.
* `notification/` e `workManager/` — notificações e tarefas em segundo plano.

## Testes

* **Testes unitários** (`app/src/test/`): repositórios, ViewModels, estado de coleção, partilha de contacto e protocolo NFC.
* **Testes instrumentados** (`app/src/androidTest/`): DAOs, navegação, notificações, workers do WorkManager, serviço HCE e ecrãs principais.

## Configuração e execução

O ficheiro `app/google-services.json` não está incluído no repositório por estar listado no `.gitignore`.

1. Abre o projeto no **Android Studio** e aguarda a sincronização do Gradle.
2. Cria um projeto na consola do **Firebase** (com Authentication e Cloud Firestore ativos) e regista a aplicação Android com o package name definido em `app/build.gradle.kts`.
3. Descarrega o teu ficheiro `google-services.json` e coloca-o em `app/google-services.json`.
4. Executa a aplicação num emulador ou dispositivo físico (para funcionalidades NFC/HCE e sensores, recomenda-se um dispositivo físico).
