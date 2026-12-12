package dev.jayanpatel.flagon.example;

import dev.jayanpatel.flagon.platform.browser.BrowserPlatform;
import dev.jayanpatel.flagon.runtime.FlagonRuntime;
import dev.jayanpatel.flagon.runtime.MainProgram;
import dev.jayanpatel.flagon.runtime.ProgramRegistry;
import org.example.blocks.BlocksGame;
import org.example.echo.EchoGame;
import org.example.rocks.RocksGame;
import org.example.snake.SnakeGame;
import org.example.spinner.SpinnerApp;
import org.lwjgl.guide.HelloWorld;

public final class ExampleMain {
    private ExampleMain() {}

    public static void main(String[] arguments) {
        FlagonRuntime.boot(BrowserPlatform.create(arguments), registry());
    }

    public static ProgramRegistry registry() {
        return new ProgramRegistry()
                .register(new MainProgram("spinner", "the example application", SpinnerApp::main))
                .register(new MainProgram("blocks", "the example game", BlocksGame::main))
                .register(new MainProgram("snake", "a snake game", SnakeGame::main))
                .register(new MainProgram("rocks", "an asteroid shooter", RocksGame::main))
                .register(new MainProgram("echo", "a tone memory game", EchoGame::main))
                .register(new MainProgram("hello-lwjgl3",
                        "LWJGL's own guide sample, built against the real LWJGL 3",
                        HelloWorld::main));
    }
}
