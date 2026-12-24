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

import network.ike.kourier.curator.view.CuratorClient;
import network.ike.kourier.curator.view.CuratorException;
import network.ike.kourier.curator.view.Desk;
import network.ike.kourier.station.app.KourierRoot;
import network.ike.kourier.station.app.StationCommand;
import network.ike.kourier.station.app.StationProgram;
import network.ike.kourier.station.app.TestAgent;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A real kourier station in a folder of the test's own, with invented messages and no mailbox.
 *
 * <p>The folder is laid out as a person's home folder is: the station is under
 * {@code .ike/kourier/stations}, and {@code .ike/kourier/bin/kourier} is the station's command,
 * which the card's view runs as a process. Here the command is a script that starts the station's
 * own command class on the test's class path, as the installed command starts it on the installed
 * one. The test itself asks the station in this process.
 */
final class ScratchStation {

    /** The station's name. */
    static final String NAME = "desk";

    private final Path home;
    private final KourierRoot root;
    private Instant next = Instant.now();

    private ScratchStation(Path home) {
        this.home = home;
        this.root = new KourierRoot(home.resolve(".ike").resolve("kourier"));
    }

    /**
     * Creates the station, sends it one invented message for each agent, and lets it work until
     * what needs a person waits for the curator.
     */
    static ScratchStation create(Path home, TestAgent... agents) throws IOException {
        ScratchStation station = new ScratchStation(home);
        Files.createDirectories(station.root.folder());
        station.run("create", "mail-adapter", "scoring", "kernel", "curator");
        for (TestAgent agent : agents) {
            station.run("launch-test", agent.word());
        }
        station.pass(6);
        station.writeCommand();
        return station;
    }

    /** The folder that stands for the person's home folder. */
    Path home() {
        return home;
    }

    /** Lets the station work through a number of passes, a minute of its clock apart. */
    void pass(int passes) {
        try (StationProgram program = new StationProgram(root.station(NAME))) {
            for (int pass = 0; pass < passes; pass++) {
                assertEquals(List.of(), program.pass(next).failures());
                next = next.plusSeconds(60);
            }
        }
    }

    /** What waits for the curator, as the station answers in this process. */
    Desk waiting() throws CuratorException {
        return Desk.parse(run("curator-waiting"));
    }

    private String run(String... words) {
        List<String> line = new ArrayList<>(List.of("--station", NAME));
        line.addAll(List.of(words));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = StationCommand.run(line.toArray(String[]::new), root, null, new ByteArrayInputStream(new byte[0]),
                new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(0, exit, err.toString(StandardCharsets.UTF_8));
        return out.toString(StandardCharsets.UTF_8);
    }

    private void writeCommand() throws IOException {
        Path command = home.resolve(CuratorClient.COMMAND);
        Files.createDirectories(command.getParent());
        String classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Files.writeString(command, "#!/bin/sh\n"
                + KourierRoot.VARIABLE + "=" + quoted(root.folder().toString()) + "\n"
                + "export " + KourierRoot.VARIABLE + "\n"
                + "CLASSPATH=" + quoted(classPath) + "\n"
                + "export CLASSPATH\n"
                + "exec " + quoted(java) + " --enable-preview --sun-misc-unsafe-memory-access=allow "
                + StationCommand.class.getName() + " \"$@\"\n");
        Files.setPosixFilePermissions(command, PosixFilePermissions.fromString("rwx------"));
    }

    private static String quoted(String word) {
        return "'" + word.replace("'", "'\\''") + "'";
    }
}
