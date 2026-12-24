# komet-kourier-plugin

Kouriers in Komet, as a Komet plugin: a card of a journal that shows what waits for a person at
a kourier station, and takes the person's decision on it.

The card is named **Kourier Curator** in the add menu of a journal. It shows the curator's view
of [IKE-Network/ike-kourier](https://github.com/IKE-Network/ike-kourier) whole, the same view the
Kourier Curator program shows in a window of its own.

Tracked in [IKE-Network/ike-issues#1506](https://github.com/IKE-Network/ike-issues/issues/1506).

## What the plugin does and does not do

- The station stays a program of its own. The card asks it through the station's command, as the
  Kourier Curator program does, and a decision made in the card reaches the station as one made
  in that program does.
- Nothing of a message is written to the knowledge base, to Komet's preferences or to its log.
- Nothing of a message is given to the Komet Assistant. The card's title is its fixed name and
  never a subject or a sender, because the Assistant can list the cards of a journal by their
  titles.

The card asks the journal to open it 1000 wide and 740 high, the size its buttons and a message
fit in. A person can drag it to another size, and a journal that is opened again keeps that size.

## Turning it on

The plugin is not part of the installed Komet. A build of Komet takes it in when `komet-desktop`
is built with the `kourier` profile:

```bash
./mvnw -pl komet-desktop -am install -Pkourier
```

With the profile on, the build stages this plugin into the image's `plugins` folder, together
with the two Kourier libraries it shows (`ike-kourier-plugin`, `ike-kourier-curator`) and the
JSON library the view reads the station's answers with.

## Which station the card reads

The card reads the stations under the person's home folder, in `.ike/kourier`. The system
property `network.ike.komet.kourier.home` names another folder to read in its place. It is for
trying the card on a station of invented messages, and for the tests.

## Build

Built as a member of the `ike-komet-wsr` working set, from the working set's root:

```bash
./mvnw -pl komet-kourier-plugin -am verify
```

The tests create a real station in a folder of their own and send it invented messages. They
read no mailbox and no person's station.
<!-- BEGIN ike-managed: developer-setup -->

## Developer Setup

New to IKE development? The
[Developer Environment guide](https://ike.network/ike-tooling/ike-build-standards/developer-environment.html)
covers IDE configuration, JDK 25 setup, and the tooling conventions
every IKE workspace expects — start there before your first build.
<!-- END ike-managed: developer-setup -->
