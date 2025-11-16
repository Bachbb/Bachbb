package com.libman;

/**
 * Separate launcher class required when packaging modular JavaFX applications with Maven.
 */
public final class AppLauncher {

    private AppLauncher() {
    }

    public static void main(String[] args) {
        LibManApp.main(args);
    }
}



