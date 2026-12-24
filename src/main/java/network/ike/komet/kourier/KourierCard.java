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

import dev.ikm.komet.kview.controls.KLWorkspace;
import dev.ikm.komet.layout.KlArea;
import dev.ikm.komet.layout.area.AreaGridSettings;
import dev.ikm.komet.layout.preferences.KlPreferencesFactory;
import dev.ikm.komet.layout_engine.blueprint.CardBlueprint;
import dev.ikm.komet.layout_engine.host.AbstractHostCard;
import dev.ikm.komet.layout_engine.host.KlCardProvider;
import dev.ikm.komet.preferences.KometPreferences;
import javafx.scene.layout.Region;
import network.ike.kourier.curator.view.CuratorPlugin;
import network.ike.kourier.plugin.KourierPlugin;

import java.util.Optional;
import java.util.UUID;

/**
 * The Kourier card of a journal: what waits for a person at a kourier station, and the person's
 * decision on it.
 *
 * <p>The card shows the curator's view of IKE-Network/ike-kourier whole, as the Kourier Curator
 * program shows it in a window of its own. The view asks the station through the station's
 * command; the station stays a program of its own, and a decision made here reaches it as one
 * made in that program does.
 *
 * <p>The card keeps nothing of a message. It writes nothing to the knowledge base, it saves no
 * preference of its own, and it logs nothing. Its title is the fixed name {@value #CARD_NAME}
 * and never a subject or a sender, because the Komet Assistant can list the cards of a journal by
 * their titles (IKE-Network/ike-issues#1506).
 */
public final class KourierCard extends AbstractHostCard {

    /** The card's name in the journal's add menu and on its tab. */
    public static final String CARD_NAME = "Kourier Curator";

    /**
     * An envelope, for the journal's add menu. It is drawn as the icons of
     * {@code dev.ikm.komet.layout.KlMenuIcons} are: on a 16 by 16 grid, as the outline of lines
     * 1.4 wide, to be shown filled.
     */
    static final String ENVELOPE = "M3 3.3L13 3.3C13.66 3.3 14.2 3.84 14.2 4.5L14.2 11.5C14.2 12.16 13.66 12.7 13 12.7"
            + "L3 12.7C2.34 12.7 1.8 12.16 1.8 11.5L1.8 4.5C1.8 3.84 2.34 3.3 3 3.3Z"
            + "M4.43 4.7L8 7.69L11.57 4.7Z"
            + "M3.2 5.5L3.2 11.3L12.8 11.3L12.8 5.5L8 9.51Z";

    /**
     * The width and the height the card asks a journal to open it at. The view shows a list beside
     * a message, with what the services recommend under the message. A journal opens a card that
     * asks for no size {@value dev.ikm.komet.kview.controls.KLWorkspace#DEFAULT_WINDOW_WIDTH} wide
     * and as high as its content, and at that size the names of the view's buttons are cut short.
     * A person can still drag the card to another size.
     */
    static final double OPENING_WIDTH = 1000;
    static final double OPENING_HEIGHT = 740;

    private final KourierPlugin plugin = new CuratorPlugin();
    private Region view;

    private KourierCard(KometPreferences preferences) {
        super(preferences);
        askForOpeningSize();
    }

    private KourierCard(KlPreferencesFactory preferencesFactory, KlArea.Factory areaFactory) {
        super(preferencesFactory, areaFactory);
        askForOpeningSize();
    }

    /** Tells the journal's workspace the size to open this card at, by the properties it reads. */
    private void askForOpeningSize() {
        fxObject().getProperties().put(KLWorkspace.WINDOW_AUTHORED_WIDTH_KEY, OPENING_WIDTH);
        fxObject().getProperties().put(KLWorkspace.WINDOW_AUTHORED_HEIGHT_KEY, OPENING_HEIGHT);
    }

    @Override
    protected String cardTitle() {
        return CARD_NAME;
    }

    /**
     * Shows the curator's view. The view is made once for as long as the card is bound: a change
     * of the journal's coordinate draws the card again, and the view does not read the knowledge
     * base, so it stays as it is.
     */
    @Override
    protected void renderContent() {
        if (view != null) {
            return;
        }
        view = plugin.create(KourierHome.context());
        setCardContent(view);
    }

    /**
     * Closes the curator's view when the card is unbound, which ends the thread it asks the
     * station on. A card bound again makes a new view.
     */
    @Override
    protected void clearContent() {
        if (view == null) {
            return;
        }
        Region closing = view;
        view = null;
        setCardContent(null);
        plugin.close(closing);
    }

    /**
     * The curator's view the card shows.
     *
     * @return the view, or empty before the card is bound and after it is unbound
     */
    public Optional<Region> view() {
        return Optional.ofNullable(view);
    }

    /** Lists the card in the journal's add menu, and makes and restores it. */
    public static final class Factory implements KlCardProvider {

        /** Makes the provider; ServiceLoader calls this. */
        public Factory() {
        }

        @Override
        public String cardName() {
            return CARD_NAME;
        }

        @Override
        public String getMenuIconShape() {
            return ENVELOPE;
        }

        @Override
        public AbstractHostCard createCard(KometPreferences windowPreferences, UUID journalTopic) {
            KlPreferencesFactory cardPreferencesFactory = KlPreferencesFactory.create(windowPreferences, KourierCard.class);
            KourierCard card = new CardFactory().create(cardPreferencesFactory);
            card.setJournalTopic(journalTopic);
            return card;
        }

        @Override
        public AbstractHostCard restoreCard(KometPreferences windowPreferences) {
            KometPreferences cardNode = windowPreferences.node(KourierCard.class.getSimpleName());
            KourierCard card = new CardFactory().restore(cardNode);
            card.revert();
            return card;
        }
    }

    private static final class CardFactory implements CardBlueprint.Factory<KourierCard> {

        @Override
        public KourierCard restore(KometPreferences preferences) {
            return new KourierCard(preferences);
        }

        @Override
        public KourierCard create(KlPreferencesFactory preferencesFactory, AreaGridSettings areaGridSettings) {
            KourierCard card = new KourierCard(preferencesFactory, this);
            card.setAreaLayout(areaGridSettings.with(this.getClass()));
            return card;
        }
    }
}
