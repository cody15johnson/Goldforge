package goldforge.worker;

import java.nio.file.Path;

import forge.MulliganDefs;

/**
 * Testable seam around {@link HeadlessBootstrap#bootstrap(Path, MulliganDefs.MulliganRule)}.
 */
@FunctionalInterface
interface BootstrapFunction {
    BootstrapContext bootstrap(Path resourcesRoot, MulliganDefs.MulliganRule mulliganRule);
}
