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

import javafx.application.Platform;
import javafx.stage.Window;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** JavaFX with no screen, for the tests: Monocle's headless platform and the waits a test needs. */
final class Headless {

    /**
     * The headless screen, as Monocle's {@code headless.geometry} reads it. Monocle's own screen
     * is 1280 by 800, and a window taller than its screen makes the render thread print an
     * exception for every frame it draws.
     */
    private static final String SCREEN = "1600x1600-32";

    private Headless() {
    }

    /** Selects Monocle's headless platform. Call before the toolkit starts. */
    static void select() {
        System.setProperty("glass.platform", "Monocle");
        System.setProperty("monocle.platform", "Headless");
        System.setProperty("headless.geometry", SCREEN);
        System.setProperty("prism.order", "sw");
        System.setProperty("prism.text", "t2k");
        System.setProperty("java.awt.headless", "true");
    }

    /** Runs work on the JavaFX thread and gives its result. */
    static <T> T onFx(Callable<T> work) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return work.call();
        }
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(work.call());
            } catch (Throwable failure) {
                result.completeExceptionally(failure);
            }
        });
        return result.get(60, TimeUnit.SECONDS);
    }

    /** Waits until a condition, read on the JavaFX thread, holds. */
    static void await(String what, Callable<Boolean> condition) throws Exception {
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(60);
        while (!onFx(condition)) {
            if (System.nanoTime() > until) {
                throw new AssertionError("not so after 60 seconds: " + what);
            }
            Thread.sleep(50);
        }
    }

    /**
     * Hides every window, and returns once the JavaFX thread has run what was queued behind
     * that. A test class calls this before it stops the store: a window left showing is laid
     * out again on the next pulse, against a store that is gone.
     */
    static void hideWindows() throws Exception {
        if (Window.getWindows().isEmpty()) {
            return;
        }
        Platform.setImplicitExit(false);
        onFx(() -> {
            for (Window window : List.copyOf(Window.getWindows())) {
                window.hide();
            }
            return null;
        });
        for (int drain = 0; drain < 3; drain++) {
            onFx(() -> null);
        }
    }
}
