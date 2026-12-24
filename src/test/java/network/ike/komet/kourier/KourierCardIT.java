/*
 * Copyright © 2026 Knowledge Graphlet / IKE Network
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package network.ike.komet.kourier;

import dev.ikm.komet.framework.view.ObservableViewNoOverride;
import dev.ikm.komet.framework.view.ViewProperties;
import dev.ikm.komet.kview.controls.KLWorkspace;
import dev.ikm.komet.layout.context.KlContext;
import dev.ikm.komet.layout_engine.host.AbstractHostCard;
import dev.ikm.komet.preferences.KometPreferences;
import dev.ikm.komet.preferences.MemoryPreferences;
import dev.ikm.tinkar.common.service.PrimitiveData;
import dev.ikm.tinkar.coordinate.Coordinates;
import dev.ikm.tinkar.entity.load.LoadEntitiesFromProtobufFile;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListView;
import javafx.scene.layout.Region;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import network.ike.kourier.curator.view.CuratorView;
import network.ike.kourier.curator.view.Desk;
import network.ike.kourier.station.app.TestAgent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.prefs.BackingStoreException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Kourier card in a window, reading a real station.
 *
 * <p>The station is created in a folder of the test's own and is sent invented messages; no
 * mailbox and no person's station is read. The card asks it as it asks a person's station:
 * through the station's command, run as a process. A card needs a store for its view context, so
 * the IKE starter set is loaded into a memory-only one.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class KourierCardIT {

    private static final File PB_STARTER_DATA = new File("target/data/ike-starter-set-reasoned-pb.zip");

    @TempDir
    static Path root;

    private ViewProperties viewProperties;
    private KometPreferences windows;
    private ScratchStation station;
    private final List<KourierCard> cards = new ArrayList<>();

    @BeforeAll
    void setup() throws Exception {
        Assumptions.assumeFalse(System.getProperty("os.name").toLowerCase().contains("win"),
                "a kourier station runs on macOS and Linux");
        assertTrue(PB_STARTER_DATA.exists(), "Starter data must be present at " + PB_STARTER_DATA.getAbsolutePath());
        try {
            Headless.select();
            Platform.startup(() -> { });
        } catch (IllegalStateException alreadyStarted) {
            // the toolkit outlives a test class
        } catch (RuntimeException | Error noToolkit) {
            Assumptions.abort("no JavaFX toolkit here: " + noToolkit.getMessage());
        }
        Platform.setImplicitExit(false);                            // a test's window closes before the next one's opens
        PrimitiveData.selectControllerByName("Load Memory-Only 64-bit Store");
        PrimitiveData.start();
        assertTrue(new LoadEntitiesFromProtobufFile(PB_STARTER_DATA).compute().getTotalCount() > 0);
        viewProperties = Headless.onFx(() -> new ObservableViewNoOverride(Coordinates.View.DefaultView())
                .makeOverridableViewProperties());
        windows = MemoryPreferences.root().node("kourier-card");

        station = ScratchStation.create(Files.createDirectories(root.resolve("home")),
                TestAgent.APPROVAL, TestAgent.CRITICAL, TestAgent.INFORMATION);
        System.setProperty(KourierHome.PROPERTY, station.home().toString());
    }

    @AfterEach
    void closeTheCards() throws Exception {
        Headless.onFx(() -> {
            for (KourierCard card : cards) {
                card.knowledgeLayoutUnbind();
                card.fxObject().getScene().getWindow().hide();
            }
            return null;
        });
        cards.clear();
        System.setProperty(KourierHome.PROPERTY, station.home().toString());
    }

    @AfterAll
    void teardown() throws Exception {
        System.clearProperty(KourierHome.PROPERTY);
        Headless.hideWindows();                                     // no window may lay itself out against a stopped store
        PrimitiveData.stop();
    }

    /** A new card, made as the journal's add menu makes it, in a window on the screen that exists only in memory. */
    private KourierCard card() throws Exception {
        return shown((KourierCard) new KourierCard.Factory().createCard(windows.node("window-" + UUID.randomUUID()),
                UUID.randomUUID()));
    }

    private KourierCard shown(KourierCard made) throws Exception {
        Headless.onFx(() -> {
            // A journal's workspace opens a card at the size the card asks for by these properties,
            // and where a card asks for no width, at the workspace's own.
            Map<Object, Object> asked = made.fxObject().getProperties();
            double width = asked.get(KLWorkspace.WINDOW_AUTHORED_WIDTH_KEY) instanceof Number number
                    ? number.doubleValue() : KLWorkspace.DEFAULT_WINDOW_WIDTH;
            double height = asked.get(KLWorkspace.WINDOW_AUTHORED_HEIGHT_KEY) instanceof Number number
                    ? number.doubleValue() : KLWorkspace.MIN_WINDOW_HEIGHT;
            Stage stage = new Stage();
            stage.setScene(new Scene((Parent) made.fxObject(), width, height));
            stage.show();
            made.setSeedParentContext(KlContext.overView(made, viewProperties.nodeView(), "Test journal"));
            made.realize();
            return null;
        });
        cards.add(made);
        return made;
    }

    /**
     * The card's view, with its controls' skins made: a list inside a split pane is in the scene
     * only once the pane has its skin, which a view shown a moment ago gets on its first pulse.
     */
    private static CuratorView view(KourierCard card) {
        CuratorView view = (CuratorView) card.view().orElseThrow();
        view.applyCss();
        view.layout();
        return view;
    }

    @SuppressWarnings("unchecked")
    private static ListView<Desk.Waiting> list(KourierCard card) {
        return (ListView<Desk.Waiting>) view(card).lookup(".curator-waiting");
    }

    private static String status(KourierCard card) {
        return ((Label) view(card).lookup(".curator-status")).getText();
    }

    /**
     * Whether a control and everything it is inside are drawn. A control's skin lays out some of
     * its parts itself, so a part that is not managed may still be drawn: only visibility counts.
     */
    private static boolean shows(Node node) {
        for (Node up = node; up != null; up = up.getParent()) {
            if (!up.isVisible()) {
                return false;
            }
        }
        return true;
    }

    /** The view's buttons that are drawn and have a name. A lookup takes one selector, not a list of them. */
    private static List<Labeled> showingButtons(KourierCard card) {
        List<Labeled> buttons = new ArrayList<>();
        CuratorView view = view(card);
        for (String selector : List.of(".button", ".toggle-button")) {
            for (Node node : view.lookupAll(selector)) {
                if (node instanceof Labeled labeled && labeled.getText() != null && !labeled.getText().isEmpty()
                        && shows(labeled)) {
                    buttons.add(labeled);
                }
            }
        }
        return buttons;
    }

    /** The names of the view's buttons that are drawn. */
    private static List<String> showing(KourierCard card) {
        return showingButtons(card).stream().map(Labeled::getText).toList();
    }

    private static Button button(KourierCard card, String text) {
        for (Node node : view(card).lookupAll(".button")) {
            if (node instanceof Button button && text.equals(button.getText()) && !button.isDisabled()) {
                return button;
            }
        }
        throw new AssertionError("No enabled button " + text);
    }

    private static List<String> kouriers(Desk desk) {
        return desk.waiting().stream().map(Desk.Waiting::kourier).sorted().toList();
    }

    /** The threads on which a curator's view asks its station. A view that is closed has none. */
    private static long askingThreads() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(thread -> thread.getName().equals("curator-view") && thread.isAlive()).count();
    }

    private static void collect(KometPreferences node, List<String> written) throws BackingStoreException {
        for (String key : node.keys()) {
            written.add(key);
            written.add(node.get(key, ""));
        }
        for (KometPreferences child : node.children()) {
            written.add(child.name());
            collect(child, written);
        }
    }

    @Test
    void theJournalsAddMenuIsGivenAFixedNameAndAnIconThatFitsItsGrid() {
        KourierCard.Factory factory = new KourierCard.Factory();
        assertEquals("Kourier Curator", factory.cardName());

        // The menu shows the icon filled, on a 16 by 16 grid.
        SVGPath icon = new SVGPath();
        icon.setContent(factory.getMenuIconShape());
        Bounds drawn = icon.getLayoutBounds();
        assertTrue(drawn.getWidth() > 8 && drawn.getHeight() > 6, drawn.toString());
        assertTrue(drawn.getMinX() >= 0 && drawn.getMinY() >= 0 && drawn.getMaxX() <= 16 && drawn.getMaxY() <= 16,
                drawn.toString());
    }

    @Test
    void theCardShowsWhatWaitsAtTheStationAndItsTitleNamesNoMessage() throws Exception {
        Desk desk = station.waiting();
        assertEquals(3, desk.waiting().size(), "the three invented messages wait for the curator");

        KourierCard card = card();
        Headless.await("the station to be read", () -> list(card).getItems().size() == 3);
        assertEquals(kouriers(desk), Headless.onFx(() -> list(card).getItems().stream().map(Desk.Waiting::kourier)
                .sorted().toList()));
        assertEquals("3 kouriers wait for the curator.", Headless.onFx(() -> status(card)));

        // The Komet Assistant can list the cards of a journal by their titles.
        String title = Headless.onFx(card::title);
        assertEquals("Kourier Curator", title);
        for (Desk.Waiting waiting : desk.waiting()) {
            assertFalse(title.contains(waiting.subject()), title);
            assertFalse(title.contains(waiting.sender()), title);
        }
    }

    /**
     * A journal opens a new card at the size the card asks for, and at the workspace's own width
     * when it asks for none. At that width, in Komet's own styles, the names of the view's buttons
     * were cut short ("Load Pictu…", "Formatt…", "Choo…"), which is why the card asks. The styles
     * of this test are JavaFX's own, whose face is narrower, so the second half of this test would
     * not by itself have shown the fault: the first half is what holds the card to asking.
     */
    @Test
    void theCardAsksTheJournalForAnOpeningSizeItsButtonsFitIn() throws Exception {
        KourierCard card = card();
        Map<Object, Object> asked = Headless.onFx(() -> card.fxObject().getProperties());
        assertEquals(KourierCard.OPENING_WIDTH, asked.get(KLWorkspace.WINDOW_AUTHORED_WIDTH_KEY));
        assertEquals(KourierCard.OPENING_HEIGHT, asked.get(KLWorkspace.WINDOW_AUTHORED_HEIGHT_KEY));
        assertTrue(KourierCard.OPENING_WIDTH > KLWorkspace.DEFAULT_WINDOW_WIDTH,
                "wider than a journal opens a card that asks for no width");
        assertTrue(KourierCard.OPENING_HEIGHT <= KLWorkspace.MAX_WINDOW_HEIGHT, "no higher than a journal lets a card open");

        Headless.await("the station to be read", () -> list(card).getItems().size() == 3);
        // The invented minutes have pictures and two forms, so every button of the view shows with them.
        Headless.onFx(() -> {
            ListView<Desk.Waiting> list = list(card);
            list.getSelectionModel().select(list.getItems().stream()
                    .filter(waiting -> waiting.subject().equals(TestAgent.INFORMATION.subject()))
                    .findFirst().orElseThrow());
            return null;
        });
        for (String name : List.of("Load Pictures", "Plain text", "Accept")) {
            try {
                Headless.await("the button " + name + " to show", () -> showing(card).contains(name));
            } catch (AssertionError notShown) {
                throw new AssertionError(notShown.getMessage() + ". The view says: " + Headless.onFx(() -> status(card))
                        + " Its buttons that show: " + Headless.onFx(() -> showing(card)), notShown);
            }
        }

        List<String> cut = Headless.onFx(() -> {
            List<String> names = new ArrayList<>();
            for (Labeled labeled : showingButtons(card)) {
                if (labeled.getWidth() + 0.5 < labeled.prefWidth(-1)) {
                    names.add(labeled.getText() + " (" + labeled.getWidth() + " of " + labeled.prefWidth(-1) + ")");
                }
            }
            return names;
        });
        assertEquals(List.of(), cut, "buttons whose names are cut short");
    }

    @Test
    void nothingOfAMessageIsWrittenToThePreferences() throws Exception {
        KometPreferences window = windows.node("window-kept");
        KourierCard card = shown((KourierCard) new KourierCard.Factory().createCard(window, UUID.randomUUID()));
        Headless.await("the station to be read", () -> list(card).getItems().size() == 3);
        Headless.onFx(() -> {
            list(card).getSelectionModel().select(0);
            card.save();
            return null;
        });

        List<String> written = new ArrayList<>();
        collect(window, written);
        assertFalse(written.isEmpty(), "the card's place in the journal is saved");
        for (Desk.Waiting waiting : station.waiting().waiting()) {
            for (String word : written) {
                assertFalse(word.contains(waiting.subject()), word);
                assertFalse(word.contains(waiting.sender()), word);
                assertFalse(word.contains(waiting.kourier()), word);
            }
        }

        // The saved card comes back as the same card, reading the station again.
        Headless.onFx(() -> {
            card.knowledgeLayoutUnbind();
            card.fxObject().getScene().getWindow().hide();
            return null;
        });
        cards.remove(card);
        AbstractHostCard restored = Headless.onFx(() -> new KourierCard.Factory().restoreCard(window));
        assertTrue(restored instanceof KourierCard, restored.getClass().getName());
        KourierCard again = shown((KourierCard) restored);
        Headless.await("the station to be read again", () -> list(again).getItems().size() == 3);
        assertEquals("Kourier Curator", Headless.onFx(again::title));
    }

    @Test
    void aCardThatIsUnboundClosesItsViewAndOneBoundAgainMakesANewView() throws Exception {
        Headless.await("the threads of earlier tests' views to end", () -> askingThreads() == 0);
        KourierCard card = card();
        Headless.await("the station to be read", () -> list(card).getItems().size() == 3);
        Region first = Headless.onFx(() -> card.view().orElseThrow());
        assertEquals(1, askingThreads());

        Headless.onFx(() -> {
            card.knowledgeLayoutUnbind();
            return null;
        });
        assertTrue(Headless.onFx(() -> card.view().isEmpty()));
        Headless.await("the view's thread to end", () -> askingThreads() == 0);

        Headless.onFx(() -> {
            card.setSeedParentContext(KlContext.overView(card, viewProperties.nodeView(), "Test journal"));
            card.realize();
            return null;
        });
        Region second = Headless.onFx(() -> card.view().orElseThrow());
        assertNotSame(first, second);
        Headless.await("the station to be read again", () -> list(card).getItems().size() == 3);
    }

    @Test
    void aFolderWithNoStationSaysSo() throws Exception {
        System.setProperty(KourierHome.PROPERTY, Files.createDirectories(root.resolve("no-station")).toString());
        KourierCard card = card();
        assertEquals("No station is on this Mac, and none of a fleet is known. Add stations in the Kourier Dashboard.",
                Headless.onFx(() -> status(card)));
        assertEquals("No station to read.", Headless.onFx(() -> ((Label) list(card).getPlaceholder()).getText()));
    }

    @Test
    void aDecisionMadeInTheCardReachesTheStation() throws Exception {
        // A station of this test's own, so the other tests' three kouriers stay as they are.
        ScratchStation own = ScratchStation.create(Files.createDirectories(root.resolve("deciding")), TestAgent.APPROVAL);
        System.setProperty(KourierHome.PROPERTY, own.home().toString());
        KourierCard card = card();
        Headless.await("the waiting kourier", () -> list(card).getItems().size() == 1);

        Headless.onFx(() -> {
            button(card, "Accept").fire();
            return null;
        });
        Headless.await("the decision to be recorded", () -> status(card).startsWith("Accepted: "));
        assertTrue(Headless.onFx(() -> status(card)).contains("The station takes it up on its next pass."));

        own.pass(4);
        assertEquals(List.of(), own.waiting().waiting(), "the station took the decision up");
        Headless.onFx(() -> {
            view(card).refresh();
            return null;
        });
        Headless.await("nothing to wait for the curator", () -> list(card).getItems().isEmpty());
    }
}
