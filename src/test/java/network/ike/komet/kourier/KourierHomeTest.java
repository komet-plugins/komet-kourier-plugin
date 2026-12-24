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

import network.ike.kourier.plugin.KourierPluginContext;
import network.ike.kourier.plugin.StationAddress;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Where the card looks for the person's stations. */
class KourierHomeTest {

    @TempDir
    Path folder;

    private String before;

    @BeforeEach
    void keepTheProperty() {
        before = System.getProperty(KourierHome.PROPERTY);
    }

    @AfterEach
    void restoreTheProperty() {
        if (before == null) {
            System.clearProperty(KourierHome.PROPERTY);
        } else {
            System.setProperty(KourierHome.PROPERTY, before);
        }
    }

    @Test
    void thePersonsHomeFolderIsReadUnlessThePropertyNamesAnother() {
        System.clearProperty(KourierHome.PROPERTY);
        assertEquals(Path.of(System.getProperty("user.home")), KourierHome.folder());

        System.setProperty(KourierHome.PROPERTY, "  ");
        assertEquals(Path.of(System.getProperty("user.home")), KourierHome.folder());

        System.setProperty(KourierHome.PROPERTY, folder.toString());
        assertEquals(folder, KourierHome.folder());
    }

    @Test
    void theViewIsGivenTheFolderAndTheStationsUnderIt() throws IOException {
        System.setProperty(KourierHome.PROPERTY, folder.toString());
        KourierPluginContext context = KourierHome.context();
        assertEquals(folder, context.home());
        assertEquals(List.of(), context.stations());

        // A station created since is there the next time the view asks.
        Path stations = folder.resolve(".ike").resolve("kourier").resolve("stations");
        Files.createFile(Files.createDirectories(stations.resolve("desk")).resolve("station.properties"));
        assertEquals(List.of(new StationAddress("localhost", "desk", true)), context.stations());
    }
}
