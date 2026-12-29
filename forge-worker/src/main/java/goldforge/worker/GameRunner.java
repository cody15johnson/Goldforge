package goldforge.worker;

/**
 * Testable seam between the worker lifecycle and the real Forge game runner.
 */
@FunctionalInterface
interface GameRunner {
    GameRunReport run(BootstrapContext context, GameRunInput input) throws Exception;
}
