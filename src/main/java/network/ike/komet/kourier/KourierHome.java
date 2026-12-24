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

import network.ike.kourier.curator.view.FleetFile;
import network.ike.kourier.plugin.KourierPluginContext;

import java.nio.file.Path;

/**
 * Where the card finds the person's kourier stations: under the person's home folder, as the
 * Kourier Curator program does.
 *
 * <p>The system property {@value #PROPERTY} names another folder to read in place of the home
 * folder. It is for trying the card on a station of invented messages, and for the tests; a
 * person's Komet does not set it.
 */
public final class KourierHome {

    /** The system property that names a folder to read in place of the person's home folder. */
    public static final String PROPERTY = "network.ike.komet.kourier.home";

    private KourierHome() {
    }

    /**
     * The folder under which {@code .ike/kourier} is looked for.
     *
     * @return the folder {@value #PROPERTY} names, or the person's home folder when it names none
     */
    public static Path folder() {
        String named = System.getProperty(PROPERTY);
        if (named == null || named.isBlank()) {
            return Path.of(System.getProperty("user.home"));
        }
        return Path.of(named);
    }

    /**
     * What the card gives the curator's view: the folder and the stations under it, read again
     * each time the view asks for them.
     *
     * @return the folder of {@link #folder()} and its stations
     */
    public static KourierPluginContext context() {
        return FleetFile.under(folder());
    }
}
