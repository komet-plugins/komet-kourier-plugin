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

/**
 * Kouriers in Komet: a card of a journal that shows what waits for a person at a kourier station
 * and takes the person's decision on it.
 *
 * <p>The card shows the curator's view of IKE-Network/ike-kourier, the same view the Kourier
 * Curator program and the Kourier Dashboard show. The station stays a program of its own: the
 * view asks it through the station's command. Nothing of a message is written to the knowledge
 * base, to Komet's preferences or to its log, and nothing of a message is given to the Komet
 * Assistant (IKE-Network/ike-issues#1506).
 */
module komet.kourier {
    // The curator's view and the interface a host shows it through. Neither is in Komet's boot
    // image: komet-desktop stages both jars into plugins/ beside this one, with the JSON library
    // the view requires, so all of them are modules of the one plugin layer.
    requires network.ike.kourier.plugin;
    requires network.ike.kourier.curator.view;

    // The host card of a journal and the provider the journal's add menu reads.
    requires dev.ikm.komet.kview;
    requires dev.ikm.komet.layout;
    requires dev.ikm.komet.preferences;
    requires javafx.controls;

    exports network.ike.komet.kourier;

    // The journal's add menu lists the card by its name; ServiceLoader makes the provider with
    // its public constructor.
    provides dev.ikm.komet.layout_engine.host.KlCardProvider
            with network.ike.komet.kourier.KourierCard.Factory;
}
