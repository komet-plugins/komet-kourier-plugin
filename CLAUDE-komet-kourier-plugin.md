# komet-kourier-plugin — Project Notes

<!-- This file is for hand-authored, project-specific information.
     It is created by ws:scaffold-init but never overwritten.
     Commit this file to git. -->

## Architecture

One card, `KourierCard`, shows the curator's view of IKE-Network/ike-kourier
(`network.ike.kourier.curator.view.CuratorPlugin`) through the host interface
`network.ike.kourier.plugin.KourierPlugin`. The view asks the station through the station's
command, run as a process; the station is never started or stopped from Komet.

## Rules that hold for every change

- Nothing of a message goes to the knowledge base, to preferences or to a log.
- Nothing of a message is given to the Komet Assistant. The card's title stays the fixed name.
- The plugin is staged into Komet's image only by `komet-desktop`'s `kourier` profile.

## Key Classes

- `KourierCard` and its `Factory` (the `KlCardProvider` the journal's add menu reads).
- `KourierHome`: the folder the stations are read under.

## Facts worth knowing

- A journal opens a card 672 wide (`KLWorkspace.DEFAULT_WINDOW_WIDTH`) and as high as its
  content, whatever size the content prefers, unless the card's pane has
  `KLWorkspace.WINDOW_AUTHORED_WIDTH_KEY` and `WINDOW_AUTHORED_HEIGHT_KEY` among its properties.
  `KourierCard` sets both; that is the plugin's one use of the `kview` module.
- The `kourier` profile of `komet-desktop` has copy steps of its own. Adding the Kourier jars to
  the shared list of plugin jars with `combine.children="append"` puts the whole list into every
  execution of the dependency plugin, the parent's unpack steps included.
- `PluginLayerInImageIT` in `komet-desktop` has a Kourier case: it passes when the plugin is not
  staged, and when it is staged it requires the card's provider and the JSON library in the
  plugin layer.

## Testing Notes

A lookup on a JavaFX node takes one selector: `lookupAll(".button, .toggle-button")` finds
nothing, so a test that reads its nodes that way passes without checking anything.

The test's styles are JavaFX's own, whose face is narrower than Komet's. A width that fits the
buttons in the test may still cut their names short in Komet: look at the card in a check Komet
after a change to its size or to the view's buttons.


`KourierCardIT` creates a real station with `ScratchStation` (the station's own classes, test
scope) and invented messages (`TestAgent`). It never reads `~/.ike`. A check in a running Komet
must set `-Dnetwork.ike.komet.kourier.home=<folder>` to a folder of invented messages as well.
