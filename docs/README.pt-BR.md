<p align="center"><a href="../README.md">English</a> · <a href="README.fr.md">Français</a> · <a href="README.es.md">Español</a> · <b>Português (Brasil)</b> · <a href="README.hi.md">हिन्दी</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.ru.md">Русский</a> · <a href="README.zh-CN.md">简体中文</a></p>

<p align="center"><img src="../publication/logo/night-owl-512.png" width="144" alt="Logo do Night Owl Launcher: uma coruja com um olho em forma de botão de reprodução e o outro fechado"></p>

<h1 align="center">Night Owl Launcher</h1>

<p align="center">Uma tela inicial Android para assistir a vídeos na cama, em um tablet.</p>

O Night Owl Launcher troca a tela inicial do seu tablet por uma página feita para escolher o que assistir: uma imagem grande, seus apps de streaming e as tendências de cada plataforma. À noite, ele para o vídeo no horário escolhido e pode perguntar se você ainda está assistindo.

Foi criado para um Pixel C com LineageOS 22.2 (Android 15). É um projeto pessoal, sem vínculo com as plataformas citadas.

## O que ele faz

**Escolher o que assistir**

- Uma imagem grande à sua escolha: uma recomendação, a última coisa que você viu, um céu cujas cores seguem a hora ou uma ilustração animada (mar, cidades, natureza, espaço, sonhos). Cada ilustração tem uma versão de dia e outra de noite, e muda com o sol da sua cidade.
- Três estilos para essa imagem: fundida na página, Material com os cantos inferiores arredondados ou em cartão.
- Seus apps de streaming, ajustados à largura da tela ou em tamanho fixo. Só aparecem os instalados.
- Fileiras de tendências de Netflix, Disney+, Prime Video, Crunchyroll, Canal+, HBO Max, TF1+ e France TV, e também de ARTE, M6+, Apple TV, Paramount+, MUBI, Pluto TV, Rakuten TV e Plex se você os instalar.
- Seus canais da Twitch, os que estão ao vivo primeiro, com a imagem deles. Basta digitar o nome. Eles abrem no app padrão do Android, Twitch ou Xtra.
- "Continuar assistindo", "Minha lista" e "Para você". As sugestões são calculadas no tablet.
- Tocar em um filme ou uma série abre o título no app dele: o filme começa, a série mostra sua página para você continuar, ou um episódio nas plataformas que não oferecem nada melhor. Os links são lembrados. Sem link, abre uma busca pelo título ou simplesmente o app. Mantenha um título pressionado para ver os detalhes, ou escolha em "Personalizar" o que um toque faz.
- Twitch, YouTube, Kick e Jellyfin têm um ícone, sem fileira de tendências. Molotov e Free TV também, mas só se você os adicionar.
- Qualquer app de streaming pode ser retirado da tela inicial e recolocado, sem desinstalar.
- Qualquer outro app pode virar uma plataforma. Se não estiver nos catálogos, ele simplesmente abre, sem recomendações.
- Um web app também: instale um site pelo navegador com "Adicionar à tela inicial" e ele entra nas suas plataformas com o próprio ícone. Se o site for preparado para isso (PWA), abre em tela cheia, como um app. Com o Firefox, suas extensões também funcionam ali, incluindo o uBlock Origin.
- A aba "Serviços" sugere serviços que você ainda não instalou e abre a página deles na sua loja de apps.

**Mostrar no Discord**

- Discord Rich Presence, desativado por padrão: seus amigos veem o app que você usa e o aparelho ("Twitch via Xtra no tablet", por exemplo), um selo de tablet ou celular e, se você quiser, o título, o pôster e o progresso. Sem pôster, o logo da plataforma ocupa o lugar. O atalho mostra o logo do app exibido, ou o do Discord, e abre as configurações.
- A exibição pode ser personalizada com prévia: a plataforma ou o vídeo como título, o texto de cada linha, o logo ou o pôster, o selo e o tempo.
- Também os vídeos vistos no Firefox, se você ativar: uma aba ou um web app, com o nome do site quando o título da página o informa. O título de uma aba privada nunca é mostrado.
- Você escolhe quais apps mostrar. Apps discretos, títulos excluídos e o modo privado nunca são mostrados.
- Seus amigos conectados, se você ativar: uma lista com foto e status, um atalho para um amigo à sua escolha e um botão duplo que empilha as fotos de quem está online. Ao tocar nele, um balão mostra o nome, o nome de usuário, o status e, se a pessoa também usa o Night Owl, o que ela está assistindo. É só para ver, sem mensagens nem chamadas. O Discord mostra você online enquanto a tela inicial está visível. Ele não informa a outros apps o resto da atividade deles (o jogo, a música).

**Organizar seus apps**

- Uma barra embaixo que lembra a barra de tarefas do Android, com seus apps fixados.
- Uma gaveta com todos os seus apps, e arrastar e soltar para mover, fixar ou ocultar.
- Outro nome e outro ícone para qualquer app, só nesta tela inicial. São sugeridos os ícones encontrados no site do serviço e nos seus pacotes de ícones, e uma imagem do tablet também serve.
- Pacotes de ícones feitos para Nova ou ADW, escolhidos em "Personalizar", aba "Apps e fileiras". Um app ausente do pacote mantém o próprio ícone.
- Apps "discretos", ocultos da gaveta. Eles abrem em "Personalizar" com o código do tablet.

**Na cama**

- A Luz noturna do Android à mão, para deixar toda a tela mais quente, vídeos incluídos.
- Um timer que pausa o vídeo no horário escolhido no relógio do Android, ou em 15 minutos, 30 minutos, 1 hora ou 2 horas.
- "Ainda está assistindo?": no horário escolhido, a pergunta aparece sobre o vídeo. Sem resposta em um minuto, o vídeo pausa e a tela apaga. Esta opção vem desativada.
- Um relógio que abre com um toque na tela inicial, disponível também como protetor de tela. À noite ele fica bem escuro.
- Um modo relaxar com oito ambientes (chuva, ondas, vento, fogueira, ruídos marrom, rosa e branco, ventilador), parada automática e um filtro que remove uma frequência escolhida, para zumbido no ouvido. Não é um tratamento. Os sons são calculados no tablet, sem arquivo de áudio nem conexão.
- Crunchyroll e Prime Video não informam o nome da série: se você permitir, a tela inicial o lê no player deles.
- A Netflix não diz qual série está passando. Com a mesma permissão, a tela inicial lê o nome na página do título ou no botão de reprodução e depois reconhece a série pela imagem. Sem ela, você pode digitar o nome uma única vez.
- O olho no canto superior direito abre as configurações do histórico, em beta. Ele fica colorido quando os títulos são registrados e riscado no modo privado: o histórico fica então oculto e nada é registrado.
- O mesmo painel mostra o histórico: onde você parou, com nome, imagem e episódio que você pode corrigir. As correções são lembradas quando o título volta.

**Personalizar**

- Oito idiomas: inglês, francês, espanhol, português, hindi, indonésio, russo e chinês simplificado. O app segue o idioma do tablet, e o Android 13 ou mais recente permite escolher um só para este app. As traduções foram feitas por uma IA e não foram revisadas por falantes nativos: correções são bem-vindas.
- Quatro layouts, nove temas de cor, incluindo o do Android, e três tamanhos de texto.
- Uma cor principal que segue o tema, o dia da semana (sete cores à escolha) ou a imagem grande.
- Os atalhos no topo da tela: vinte e quatro botões à escolha, reordenados arrastando.
- Dois botões duplos com um balão: “Twitch ao vivo” empilha as imagens dos canais adicionados que estão ao vivo, e “Fim da noite” mostra o tempo até a pausa do timer, com os episódios que ainda cabem. Quando a plataforma não informa a duração do vídeo, só o tempo restante aparece.
- Outros três do mesmo tipo: “Para retomar” empilha os pôsteres dos títulos não terminados, com o tempo que falta em cada um; “Bateria” diz quando ela vai acabar e se dura até o fim do filme (Android 12 ou mais recente, quando o Android dá uma estimativa); “Minha semana” mostra o tempo assistido nas últimas sete noites. Essa contagem precisa do acompanhamento da reprodução, para no modo privado e fica no tablet, criptografada com o histórico.
- Os apps fixados na barra de baixo.
- A ordem, o nome e a visibilidade de cada fileira, a forma e o tamanho dos logos, os textos mostrados.
- Uma página de status dos serviços: app instalado, catálogo recebido, acompanhamento da reprodução ativado.

Para abrir as configurações, toque no botão de ajustes no topo da tela ou mantenha a imagem grande pressionada.

## Instalação

É preciso ter Android 11 ou mais recente. Só o Pixel C com Android 15 é visado; em um celular ou outro tablet a exibição pode falhar.

### Com o APK

1. Baixe o APK na página "Releases" do repositório.
2. Abra-o no tablet e permita a instalação se o Android pedir.
3. Abra o Night Owl Launcher: o próprio app se oferece para ser sua tela inicial. Você também pode fazer isso depois, em "Personalizar", seção "Tela inicial e privacidade".

Para voltar à tela inicial anterior: configurações do Android, Apps, Apps padrão, App de início.

### Compilar o app

O projeto é escrito em Java, sem Gradle nem biblioteca externa. Você precisa de um JDK (17 recomendado), do SDK do Android com a plataforma `android-35` e as `build-tools`, e do Bash (Git Bash no Windows).

Primeiro crie sua própria chave de assinatura, uma única vez. Troque `PASSWORD` pela sua senha e guarde-a em um arquivo `accueil-cle.mdp` ao lado da chave (o git ignora os dois):

```bash
keytool -genkeypair -keystore accueil-cle.jks -alias accueil -keyalg RSA -keysize 2048 \
  -validity 10000 -storepass PASSWORD -keypass PASSWORD -dname "CN=Accueil"
```

Depois, compile:

```bash
export ANDROID_HOME=/path/to/the/sdk
./construire.sh
```

O resultado é `NightOwlLauncher.apk`. Guarde sua chave: sem ela, não dá mais para atualizar o app instalado. Um APK assinado com outra chave não substitui o de "Releases", então é preciso desinstalá-lo antes.

### Adicionar o Discord Rich Presence

Este módulo é opcional. Ele usa o Social SDK do Discord, que é proprietário e por isso não está neste repositório.

1. No [portal de desenvolvedores do Discord](https://discord.com/developers/applications), crie um aplicativo. Em OAuth2, ative "Public Client" e adicione o redirecionamento `discord-APPLICATION_ID:/authorize/callback`.
2. Coloque `discord-APPLICATION_ID` em `res/values/discord.xml`, com o seu identificador.
3. Ative o Social SDK na página do aplicativo, baixe a versão C++ e descompacte-a em uma pasta `discord/` na raiz do projeto (o git a ignora).
4. Instale o NDK com o SDK do Android e execute `./construire.sh`.

### Traduzir

Os textos ficam em `res/values/strings.xml` (inglês, usado quando falta um idioma) e em um arquivo `res/values-xx/strings.xml` por idioma. Para adicionar um idioma, traduza esse arquivo, declare o idioma em `res/xml/langues.xml` e coloque o código dele no texto `langue`. Os nomes no código e os comentários estão quase todos em francês.

## Permissões

| Permissão | Para quê | Necessária |
|---|---|---|
| Internet | Receber as tendências, as imagens e a previsão do tempo | Sim |
| Ver os apps instalados | Mostrar a gaveta e reconhecer os apps de streaming | Sim |
| Alarmes exatos | Acionar o timer e a pergunta da noite na hora certa | Sim |
| Serviço em primeiro plano, reprodução de áudio | Manter o modo relaxar com a tela apagada e parar o vídeo no fim do timer | Sim, só nesses momentos |
| Enviar notificações | Mostrar o botão "Parar" do modo relaxar | Não, pedida no primeiro som |
| Executar ao iniciar | Retomar o timer depois de reiniciar | Sim |
| Modificar configurações seguras | Ativar a Luz noturna com um toque | Não, só via `adb`. Sem ela, o botão abre a configuração do Android |
| Acesso às notificações | Saber o título em reprodução, para "Continuar assistindo" e para o Discord. O Android não oferece acesso mais restrito. O app não lê as notificações | Não, desativado por padrão |
| Acessibilidade | Mostrar "Ainda está assistindo?" sobre o vídeo e apagar a tela. Este serviço não recebe o conteúdo da tela | Não, desativado por padrão |
| Acessibilidade, segundo serviço (beta) | Ler o nome da série e o episódio na Netflix (início e páginas dos títulos) e no player da Crunchyroll e do Prime Video, que não os informam. Nenhum outro app é lido, e nada no modo privado | Não, desativado por padrão |

As três últimas são concedidas à mão nas configurações do Android. Se o Android as bloquear porque o app veio de um APK, abra a página de informações do app, depois o menu no canto superior direito, e escolha "Permitir configurações restritas".

## Privacidade

O app não tem conta própria, anúncios, análise de uso nem servidor próprio. O histórico, a lista, os nomes de séries que você informa e as imagens das séries sem nome são criptografados no tablet, com uma chave que não sai dele. O acesso à sua conta do Discord também, se você a conectar. As configurações e os catálogos recebidos não são criptografados. Nada entra nos backups do Android.

Ele contata diretamente estes servidores, que portanto veem seu endereço IP:

| Servidor | O que é enviado | Quando |
|---|---|---|
| OmniCatalogs e Streaming Catalogs (`*.baby-beamup.club`) | A plataforma pedida. O segundo serve de reserva | Ao abrir a tela inicial, no máximo a cada 12 horas, ou se você pedir |
| Wikidata (`query.wikidata.org`) | Os identificadores IMDb dos títulos recebidos e o idioma do app. O nome dos títulos de "Continuar assistindo" e "Minha lista" que não estão nas tendências, e o do título atual para o Discord | Quando chegam títulos novos e depois toda semana para os ainda incompletos. Uma vez por título e por inicialização para achar a imagem |
| Cinemeta (`v3-cinemeta.strem.io`) | O identificador do título na imagem grande. O nome desses mesmos títulos se o Wikidata não os conhecer. O nome de uma série da Netflix, lido na tela ou digitado por você, e depois o identificador dela para corrigir o número do episódio | Quando faltam o ano e a duração. Uma vez por título e por inicialização para a imagem e as temporadas |
| JustWatch (`apis.justwatch.com`) | As plataformas instaladas. O nome de um título que você abre se o link ainda não for conhecido | Quando um título das tendências não tem link, no máximo a cada 12 horas. Quando você abre um título sem link recente |
| Metahub (`images.metahub.space`) | O identificador dos títulos cuja imagem é mostrada | Ao mostrar; depois a imagem é guardada, exceto a de um título buscado pelo nome |
| Twitch (`static-cdn.jtvnw.net`) | O nome dos canais que você adicionou | A cada dois minutos enquanto a tela inicial está visível. Nunca no modo privado |
| Open-Meteo (`api.open-meteo.com`, `geocoding-api.open-meteo.com`) | As coordenadas da cidade escolhida, ou o nome que você busca | Relógio de dia, a cada 30 minutos. A previsão pode ser desativada |
| Discord (`discord.com` e seus servidores) | Sua autorização, depois o app que você usa, o tipo de aparelho (tablet ou celular), o título e o progresso se você permitir, e o endereço das imagens. O próprio Discord as baixa de PreMiD (`cdn.rcd.gg`), GitHub ou Metahub. Você também aparece online | Só se você conectar sua conta, durante um vídeo e por dez minutos depois de uma pausa |
| Discord, para seus amigos (`discord.com`, `cdn.discordapp.com`) | Seu acesso e o endereço das fotos mostradas. O Discord devolve a lista dos seus amigos, o status deles e o que assistem com o Night Owl, guardados só na memória. O identificador do amigo escolhido fica nas configurações. Você também aparece online | Só se você ativar "Ver meus amigos", enquanto a tela inicial está visível e por um minuto depois. Nunca no modo privado |
| O site de um web app que você adiciona | O endereço que você digitou | Ao adicioná-lo e depois ao abrir "Nome e ícone" para ele |
| O site de uma plataforma de streaming, ou o que você informar | Uma visita à página inicial | Ao abrir "Nome e ícone" para ela, ou se você pedir. O endereço fica no tablet |

A cidade inicial é Paris: mude-a em "Personalizar", aba "Na cama". O app não pede sua localização.

O modo privado para o histórico, não essas trocas. Quando você abre um filme, o link ou o título é passado ao app da plataforma.

## Limites conhecidos

- As tendências vêm de serviços de terceiros não oficiais. Se eles mudarem ou pararem, as fileiras deixam de ser atualizadas.
- As tendências são as da França, qualquer que seja o idioma do app. Um título sem tradução no Wikidata mantém o nome recebido.
- Algumas plataformas não têm link direto para seus títulos. O app abre então na página inicial dele.
- A tela inicial não consegue ver se você está conectado a um serviço. Você mesmo anota.
- O acompanhamento da reprodução depende do que cada plataforma informa ao Android.
- O Firefox nem sempre dá o nome do site. O Discord mostra então "Firefox" e o título, e a tela inicial não consegue filtrar os sites.
- No Pixel C, a Luz noturna só funciona se "Desativar sobreposições de HW" estiver ativado nas opções do desenvolvedor. O Android esquece isso a cada reinício.
- O timer pede uma pausa: um app de vídeo pode ignorá-la. A tela apaga então depois do tempo definido no Android.
- Nenhum app consegue manter visível a verdadeira barra de tarefas do Android: a de baixo é uma imitação. Cada uma tem sua lista de apps, porque o Android reserva a dele para a própria tela inicial.
- No Android 12, a permissão de alarme do timer é pedida, mas não foi testada.

## Créditos

- Títulos e tendências: OmniCatalogs, Streaming Catalogs, Cinemeta e Metahub.
- Títulos traduzidos, descrições e links diretos: [Wikidata](https://www.wikidata.org/), sob CC0.
- Links diretos: JustWatch, por um serviço que ele não documenta nem oferece a outros apps. Pode parar de funcionar; os links do Wikidata assumem então.
- Previsão do tempo: [Open-Meteo](https://open-meteo.com/), sob [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- Fontes: [Bricolage Grotesque](https://github.com/ateliertriay/bricolage) e [Instrument Sans](https://github.com/Instrument/instrument-sans), sob [SIL Open Font License 1.1](../licences/OFL-1.1.txt).
- Botão "Todos os apps": Android Open Source Project, Launcher3, sob [Apache 2.0](../licences/Apache-2.0.txt).
- Ilustrações: desenhos feitos para este projeto, produzidos pelos scripts da pasta `illustrations/`.

Os nomes e logos das plataformas pertencem aos seus donos. Eles só servem para designar os apps. Os pôsteres e as imagens de filmes são carregados ao serem mostrados e não estão neste repositório.

## Licença

O código, as ilustrações e o logo estão sob a [EUPL 1.2](../LICENSE), a Licença Pública da União Europeia. Você pode usar, modificar e redistribuir, inclusive comercialmente. Se distribuir uma versão modificada, mantenha os avisos, compartilhe o código-fonte e continue sob a EUPL ou uma licença compatível.

As fontes e o botão "Todos os apps" mantêm suas próprias licenças, indicadas nos créditos e incluídas em `licences/`.
